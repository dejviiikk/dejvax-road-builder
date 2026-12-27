package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.road.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

public final class RoadEditor {
    public static final class Session {
        public final List<RoadPlanner.Point> points = new ArrayList<>();
        public RoadSettings settings = RoadSettings.preset("city");
        public RoadOptions options = RoadOptions.defaults();
        public final List<RoadPlanner.Route> staged = new ArrayList<>();
        public final List<BlockPos> attachments = new ArrayList<>();
        public ResourceKey<Level> dimension;
        List<RoadPlanner.Cell> preview = List.of();
        long previewUntil;
        Map<BlockPos, BlockState> observed = Map.of();
        Undo undo;
        public void invalidate() { preview = List.of(); previewUntil = 0; observed = Map.of(); }
    }
    record Change(BlockPos pos, BlockState before, BlockState after) {}
    record Undo(ResourceKey<Level> dimension, List<Change> changes) {}
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static Job active;
    private static int ticks;
    private static final class Job {
        final ServerPlayer player;
        final ServerLevel level;
        final Session session;
        final List<Change> changes;
        final List<Change> applied = new ArrayList<>();
        final boolean undo;
        int index, skipped;
        Job(ServerPlayer player, Session session, List<Change> changes, boolean undo) {
            this.player = player; this.level = player.level(); this.session = session; this.changes = changes; this.undo = undo;
        }
    }
    public static Session session(ServerPlayer player) { return SESSIONS.computeIfAbsent(player.getUUID(), id -> new Session()); }
    public static void message(ServerPlayer player, String text) { player.sendSystemMessage(Component.literal("[Dejvax] " + text)); }
    private static boolean allowed(ServerPlayer player) {
        return player.isCreative() && net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS).test(player.createCommandSourceStack());
    }
    public static void requireBuilder(ServerPlayer player) {
        if (!allowed(player)) {
            throw new IllegalArgumentException("Editor vyžaduje Creative a oprávnění operátora úrovně 2.");
        }
        if (active != null) throw new IllegalArgumentException("Probíhá stavba nebo vracení změn. Počkej na dokončení.");
    }
    public static void requirePlanner(ServerPlayer player) {
        if(player.isSpectator())throw new IllegalArgumentException("Editor není dostupný divákům.");
    }
    public static void addPoint(ServerPlayer player, BlockPos pos) {
        requirePlanner(player);
        Session s = session(player);
        if ((!s.points.isEmpty() || !s.staged.isEmpty() || !s.attachments.isEmpty()) && !player.level().dimension().equals(s.dimension)) throw new IllegalArgumentException("Nejprve vymaž síť: /road clear.");
        if (s.points.size() >= 16) throw new IllegalArgumentException("Nejvýše 16 bodů; /road clear vymaže výběr.");
        var point = new RoadPlanner.Point(pos.getX(), pos.getY(), pos.getZ());
        if (!s.points.isEmpty() && s.points.getLast().equals(point)) throw new IllegalArgumentException("Vyber jiný bod.");
        s.dimension = player.level().dimension(); s.points.add(point); s.invalidate();
        message(player, "Bod " + s.points.size() + ": " + pos.toShortString() + ". /road preview zobrazí náhled; /road otevře editor.");
    }
    public static void stage(ServerPlayer player) {
        requirePlanner(player); Session s=session(player);
        if(s.staged.size()+s.attachments.size()>=7)throw new IllegalArgumentException("Síť smí obsahovat nejvýše 8 tras.");
        RoadPlanner.plan(s.points,s.settings,s.options);
        s.staged.add(new RoadPlanner.Route(s.points,s.settings,s.options));s.points.clear();s.invalidate();
        message(player,"Trasa přidána do sítě. Vyber body další trasy nebo zobraz /road preview. Křížení se sjednotí automaticky.");
    }
    public static void attach(ServerPlayer player,BlockPos pos) {
        requirePlanner(player);Session s=session(player);
        if((!s.points.isEmpty() || !s.staged.isEmpty() || !s.attachments.isEmpty()) && !player.level().dimension().equals(s.dimension))throw new IllegalArgumentException("Nejprve /road clear.");
        if(s.staged.size()+s.attachments.size()>=7)throw new IllegalArgumentException("Příliš mnoho tras.");
        var connection=RoadConnections.inspect(player,pos,s.options);
        if(s.attachments.contains(pos))throw new IllegalArgumentException("Tato cesta je už připojena.");
        s.dimension=player.level().dimension();s.attachments.add(pos.immutable());s.invalidate();
        BlockPos center=connection.center();
        message(player,"Připojena stávající cesta. Střed: "+center.toShortString()+". Přidej jej jako bod nové trasy příkazem /road point "+center.getX()+" "+center.getY()+" "+center.getZ()+".");
    }
    public static void preview(ServerPlayer player) {
        requireBuilder(player);
        Session s = session(player);
        if (!player.level().dimension().equals(s.dimension)) throw new IllegalArgumentException("Vyber alespoň dva body v této dimenzi.");
        s.invalidate();
        Map<BlockPos,BlockState> observed=new LinkedHashMap<>();
        List<RoadPlanner.Cell> plan = planNetwork(player,observed);
        changes(player, plan, s.settings, s.options, observed);
        s.preview = plan; s.previewUntil = player.level().getGameTime() + 600;
        s.observed=Map.copyOf(observed);
        message(player, "Náhled na 30 sekund: " + plan.size() + " povrchových bloků. Barvy: asfalt šedě, značení bíle/žlutě, chodník modře, obruba oranžově. Potvrď /road build.");
    }
    public static List<RoadPlanner.Cell> planNetwork(ServerPlayer player,Map<BlockPos,BlockState> observed) {
        Session s=session(player);
        if(!player.level().dimension().equals(s.dimension))throw new IllegalArgumentException("Vyber body v této dimenzi.");
        List<RoadPlanner.Route> routes=new ArrayList<>(s.staged);
        for(BlockPos pos:s.attachments){var connection=RoadConnections.inspect(player,pos,s.options);routes.add(connection.route());observed.putAll(connection.observed());}
        if(!s.points.isEmpty())routes.add(new RoadPlanner.Route(s.points,s.settings,s.options));
        return AdvancedRoadPlanner.network(routes);
    }
    private static List<Change> changes(ServerPlayer player, List<RoadPlanner.Cell> plan, RoadSettings settings, RoadOptions options, Map<BlockPos,BlockState> observed) {
        var level = player.level();
        Map<BlockPos,Change> changes = new LinkedHashMap<>();
        for (var cell : plan) {
            var p = cell.point();
            BlockPos surface = new BlockPos(p.x(), p.y(), p.z());
            // Fill only empty/replaceable space, stop at real support. No unbounded columns.
            for(int depth=1;depth<=options.foundationDepth();depth++) {
                BlockPos pos=surface.below(depth);validatePosition(player,pos);
                BlockState before=level.getBlockState(pos);observed.put(pos,before);
                // A solid existing foundation (including bedrock) is observed, never replaced.
                if(!before.isAir() && !before.canBeReplaced() && before.getFluidState().isEmpty() && !before.hasBlockEntity())break;
                protect(level,pos,before);
                putChange(changes,pos,before,Blocks.STONE.defaultBlockState());
                if(depth==options.foundationDepth()) {
                    BlockPos base=pos.below();validatePosition(player,base);BlockState support=level.getBlockState(base);observed.put(base,support);
                    if(support.isAir() || support.canBeReplaced() || !support.getFluidState().isEmpty() || support.hasBlockEntity())
                        throw new IllegalArgumentException("Podloží chybí nebo je nevhodné v limitu "+options.foundationDepth()+" na "+surface.toShortString());
                }
            }
            int raised=cell.raised()?1:0;
            for (int h = 0; h <= 3+raised; h++) {
                BlockPos pos = surface.above(h);
                validatePosition(player, pos);
                BlockState before = level.getBlockState(pos);
                observed.put(pos,before);protect(level,pos,before);
                BlockState after=h==0 && raised==1 ? RoadBlocks.BLOCKS.get("curb").defaultBlockState()
                    : h==raised ? RoadBlocks.state(cell,settings) : Blocks.AIR.defaultBlockState();
                if(h>0 && !before.equals(after) && !before.isAir() && !before.canBeReplaced()
                    && !(options.earthworks() && natural(before)) && !before.is(RoadBlocks.BLOCKS.get("traffic_island")) && !before.is(RoadBlocks.BLOCKS.get("median_strip")))
                    throw new IllegalArgumentException("Překážka nad silnicí na "+pos.toShortString()+". Zemní práce dovolí jen přírodní zeminu/kámen.");
                putChange(changes,pos,before,after);
            }
        }
        if(changes.size()>200_000)throw new IllegalArgumentException("Operace přesahuje 200 000 změn; rozděl ji.");
        // Foundations first, then surfaces, then clearing/raised features.
        return changes.values().stream().sorted(Comparator.comparingInt(c->c.pos().getY())).toList();
    }
    private static void putChange(Map<BlockPos,Change> changes,BlockPos pos,BlockState before,BlockState after) {
        if(!before.equals(after)) {
            Change old=changes.putIfAbsent(pos,new Change(pos,before,after));
            if(old!=null && !old.after().equals(after))throw new IllegalArgumentException("Konfliktní výšky povrchu nebo podloží na "+pos.toShortString());
        }
    }
    private static void protect(ServerLevel level,BlockPos pos,BlockState state) {
        if(state.hasBlockEntity() || state.getDestroySpeed(level,pos)<0 || !state.getFluidState().isEmpty())throw new IllegalArgumentException("Chráněný blok, kapalina nebo blok s daty na "+pos.toShortString());
    }
    private static boolean natural(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.COARSE_DIRT)
            || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM) || state.is(Blocks.GRAVEL)
            || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.ANDESITE) || state.is(Blocks.DIORITE)
            || state.is(Blocks.GRANITE) || state.is(Blocks.DEEPSLATE) || state.is(Blocks.TUFF) || state.is(Blocks.CLAY)
            || state.is(Blocks.MUD) || state.is(Blocks.SNOW_BLOCK);
    }
    private static void validatePosition(ServerPlayer player, BlockPos pos) {
        var level = player.level();
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) throw new IllegalArgumentException("Trasa je mimo hranice světa.");
        if (!level.hasChunkAt(pos)) throw new IllegalArgumentException("Trasa zasahuje nenačtené chunky. Přesuň se blíž nebo ji zkrať.");
        if (!level.mayInteract(player, pos) || level.getServer().isUnderSpawnProtection(level, pos, player)) throw new IllegalArgumentException("Na této trase nemáš stavební oprávnění.");
    }
    public static void build(ServerPlayer player) {
        requireBuilder(player);
        Session s = session(player);
        if (s.preview.isEmpty() || player.level().getGameTime() > s.previewUntil || !player.level().dimension().equals(s.dimension)) {
            s.invalidate(); throw new IllegalArgumentException("Nejprve zobraz aktuální náhled příkazem /road preview.");
        }
        for(var entry:s.observed.entrySet()) {
            validatePosition(player,entry.getKey());
            if(!player.level().getBlockState(entry.getKey()).equals(entry.getValue())) {s.invalidate();throw new IllegalArgumentException("Svět se od náhledu změnil. Zopakuj /road preview.");}
        }
        var changes = changes(player, s.preview, s.settings, s.options, new HashMap<>());
        if (changes.isEmpty()) throw new IllegalArgumentException("Silnice už odpovídá náhledu; není co stavět.");
        active = new Job(player, s, changes, false); s.invalidate();
        message(player, "Stavím " + changes.size() + " změn, po 512 blocích za tick.");
    }
    public static void undo(ServerPlayer player) {
        requireBuilder(player);
        Session s = session(player);
        if (s.undo == null) throw new IllegalArgumentException("V této relaci není stavba k vrácení.");
        if (!player.level().dimension().equals(s.undo.dimension())) throw new IllegalArgumentException("Vrať se do dimenze poslední stavby.");
        List<Change> reverse = new ArrayList<>();
        for (Change c : s.undo.changes().reversed()) {
            validatePosition(player, c.pos());
            reverse.add(new Change(c.pos(), c.after(), c.before()));
        }
        active = new Job(player, s, reverse, true); s.invalidate();
        message(player, "Vracím poslední stavbu. Později změněné bloky budou přeskočeny.");
    }
    public static void tick(MinecraftServer server) {
        ticks++;
        if (active != null) {
            Job job = active;
            int budget = 512;
            while (budget-- > 0 && job.index < job.changes.size()) {
                Change c = job.changes.get(job.index++);
                // Never overwrite concurrent edits, unload chunks, or newly introduced data blocks.
                if (!job.player.level().dimension().equals(job.level.dimension()) || job.player.hasDisconnected() || !allowed(job.player)) {
                    job.skipped += job.changes.size() - job.index + 1;
                    job.index = job.changes.size(); break;
                }
                try { validatePosition(job.player, c.pos()); }
                catch (IllegalArgumentException ex) { job.skipped++; continue; }
                if (!job.level.getBlockState(c.pos()).equals(c.before())) { job.skipped++; continue; }
                if (job.level.setBlock(c.pos(), c.after(), 3)) job.applied.add(c);
                else job.skipped++;
            }
            if (job.index >= job.changes.size()) {
                if (job.undo) job.session.undo = null;
                else if (!job.applied.isEmpty()) job.session.undo = new Undo(job.level.dimension(), List.copyOf(job.applied));
                message(job.player, "Dokončeno: " + job.applied.size() + " změn, přeskočeno " + job.skipped + ". " + (job.undo ? "" : "Vrácení: /road undo (do odpojení nebo restartu)."));
                active = null;
            }
        }
        if (ticks % 10 == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                Session s = SESSIONS.get(player.getUUID());
                if (s == null || s.preview.isEmpty()) continue;
                if (!player.level().dimension().equals(s.dimension) || player.level().getGameTime() > s.previewUntil) { s.invalidate(); continue; }
                // Sample at most 400 nearby surface points per refresh, no world mutation.
                int stride = Math.max(1, (s.preview.size() + 399) / 400);
                for (int i = 0; i < s.preview.size(); i += stride) {
                    var c = s.preview.get(i); var p = c.point();
                    if (player.distanceToSqr(p.x(), p.y(), p.z()) > 96 * 96) continue;
                    int color = switch (c.surface()) {
                        case ASPHALT -> 0x777777; case WHITE -> 0xffffff; case YELLOW -> 0xffdd33;
                        case CURB -> 0xff9944; case SIDEWALK -> 0x44bbff; case SHOULDER -> 0x99bb55; case DRAIN -> 0x444466;
                        case CROSSWALK, STOP, ARROW -> 0xffffff; case ISLAND, MEDIAN -> 0x55cc66;
                    };
                    player.level().sendParticles(player, new DustParticleOptions(color, 1.0f), true, false,
                        p.x() + 0.5, p.y() + 1.08+(c.raised()?1:0), p.z() + 0.5, 1, 0, 0, 0, 0);
                }
            }
            SESSIONS.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null && (active == null || !active.player.getUUID().equals(id)));
        }
    }
    public static void reset() { SESSIONS.clear(); active = null; ticks = 0; }
    private RoadEditor() {}
}
