package cz.dejvax.roadbuilder.manual;

import cz.dejvax.roadbuilder.*;
import cz.dejvax.roadbuilder.road.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import java.io.*;
import java.util.*;
import static cz.dejvax.roadbuilder.manual.BlueprintProgress.Status;

public final class ManualConstruction {
    private static BlueprintStore store;
    private static String loadError;
    private static final Map<UUID,Map<String,BlockState>> PALETTES=new HashMap<>();
    private static final Map<UUID,ArrayDeque<BlueprintPackets.Page>> TRANSFERS=new HashMap<>();
    private static final Map<String,BlockState> STATES=new HashMap<>();
    private static final Map<UUID,Set<Block>> MATERIALS=new HashMap<>();
    private static final Map<UUID,Scan> SCANS=new HashMap<>();
    private static int ticks;
    private static final class Scan {
        final Blueprint project;int cursor,targets;final int[] counts=new int[5];final Map<String,Boolean> sections=new HashMap<>();
        Scan(Blueprint project){this.project=project;}
    }
    public static void start(MinecraftServer server){
        reset();
        try{
            var loaded=new BlueprintStore(server.getWorldPath(LevelResource.ROOT).resolve("dejvax-road-builder/projects.json"));
            for(var p:loaded.all())for(var e:p.entries()){state(e.state());state(e.original());}
            store=loaded;
        }
        catch(IOException|IllegalArgumentException e){store=null;loadError=e.getMessage();org.slf4j.LoggerFactory.getLogger(RoadBuilder.ID).error("Manual projects disabled to preserve unreadable save",e);}
    }
    public static BlueprintStore store(){if(store==null)throw new IllegalArgumentException("Projekty nejsou dostupné: "+(loadError==null?"svět se načítá":loadError));return store;}
    public static void reset(){store=null;loadError=null;PALETTES.clear();TRANSFERS.clear();STATES.clear();MATERIALS.clear();SCANS.clear();ticks=0;}
    public static void disconnected(UUID player){PALETTES.remove(player);TRANSFERS.remove(player);SCANS.remove(player);}
    public static BlockState state(String value){
        return STATES.computeIfAbsent(value,key->{
            try{return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK,key,false).blockState();}
            catch(Exception e){throw new IllegalArgumentException("Neznámý stav bloku v projektu: "+key);}
        });
    }
    public static void palette(ServerPlayer player,String role,BlockState state){
        if(state.isAir() || state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getBlock().asItem()==net.minecraft.world.item.Items.AIR)
            throw new IllegalArgumentException("Paleta vyžaduje položitelný suchý blok bez uložených dat.");
        PALETTES.computeIfAbsent(player.getUUID(),id->new HashMap<>()).put(role,state);
        RoadEditor.message(player,"Paleta "+role+": "+BlockStateParser.serialize(state)+". Použije se při vytvoření dalšího projektu.");
    }
    public static void resetPalette(ServerPlayer player){PALETTES.remove(player.getUUID());}
    public static Map<String,String> palette(ServerPlayer player){Map<String,String> result=new TreeMap<>();PALETTES.getOrDefault(player.getUUID(),Map.of()).forEach((k,v)->result.put(k,BlockStateParser.serialize(v)));return result;}
    public static void restorePalette(ServerPlayer player,Map<String,String> palette){resetPalette(player);palette.forEach((k,v)->palette(player,k,state(v)));}
    public static void create(ServerPlayer player,String name){
        save(player,name,null);
    }
    public static Blueprint save(ServerPlayer player,String name,Blueprint previous){
        RoadEditor.requirePlanner(player);
        var session=RoadEditor.session(player);var cells=RoadEditor.planNetwork(player,new HashMap<>());
        var palette=PALETTES.getOrDefault(player.getUUID(),Map.of());
        LinkedHashMap<Blueprint.Position,Blueprint.Entry> entries=new LinkedHashMap<>();
        for(var cell:cells){
            var p=cell.point();BlockPos pos=new BlockPos(p.x(),p.y(),p.z());
            checkPosition(player,pos);
            int raised=cell.raised()?1:0;
            BlockState expected=palette.getOrDefault(cell.surface().name().toLowerCase(Locale.ROOT),RoadBlocks.state(cell,session.settings));
            // A replacement keeps axis/facing defaults explicit: custom block properties come from the supplied state.
            add(entries,pos,raised==1?palette.getOrDefault("curb",RoadBlocks.BLOCKS.get("curb").defaultBlockState()):expected,Blueprint.Role.SURFACE);
            if(raised==1)add(entries,pos.above(),expected,Blueprint.Role.SURFACE);
            for(int h=raised+1;h<=raised+3;h++)add(entries,pos.above(h),Blocks.AIR.defaultBlockState(),Blueprint.Role.CLEARANCE);
            for(int depth=1;depth<=session.options.foundationDepth();depth++){
                BlockPos below=pos.below(depth);checkPosition(player,below);
                BlockState actual=player.level().getBlockState(below);
                if(!actual.isAir() && !actual.canBeReplaced() && actual.getFluidState().isEmpty())break;
                add(entries,below,palette.getOrDefault("foundation",Blocks.STONE.defaultBlockState()),Blueprint.Role.FOUNDATION);
            }
        }
        for(var e:entries.values())checkPosition(player,pos(e));
        Map<Blueprint.Position,String> originals=new HashMap<>();
        if(previous!=null)for(var e:previous.entries())originals.put(e.position(),e.original());
        List<Blueprint.Entry> snapshot=entries.values().stream().map(e->new Blueprint.Entry(e.position(),e.state(),e.role(),originals.getOrDefault(e.position(),BlockStateParser.serialize(player.level().getBlockState(pos(e)))))).toList();
        var design=new Blueprint.Design(RoadEditor.routes(player,new HashMap<>()),palette(player),session.options.foundationDepth());
        var project=new Blueprint(previous==null?UUID.randomUUID():previous.id(),player.getUUID(),name,player.level().dimension().identifier().toString(),previous==null?40:previous.opacity(),previous==null||previous.visible(),snapshot,design,previous!=null&&previous.paused(),previous==null?14:previous.viewMask());
        write(()->{if(previous==null)store().add(project);else store().update(project);});changed(player,project.id());
        RoadEditor.message(player,"Uložen ruční projekt „"+name+"“: "+project.entries().size()+" požadavků. Šablona svět nemění; stav bloky běžným způsobem. /road project materials ukáže soupis.");
        return project;
    }
    public static void update(ServerPlayer player,Blueprint project){
        if(!project.owner().equals(player.getUUID()))throw new IllegalArgumentException("Cizí projekt.");
        write(()->store().update(project));changed(player,project.id());
    }
    public static void changed(ServerPlayer player,UUID id){MATERIALS.remove(id);SCANS.remove(player.getUUID());sync(player);}
    private static void add(Map<Blueprint.Position,Blueprint.Entry> entries,BlockPos pos,BlockState state,Blueprint.Role role){
        var key=new Blueprint.Position(pos.getX(),pos.getY(),pos.getZ());var entry=new Blueprint.Entry(key,BlockStateParser.serialize(state),role);
        var old=entries.putIfAbsent(key,entry);
        if(old!=null && !old.state().equals(entry.state()))throw new IllegalArgumentException("Šablona má konfliktní výšku na "+pos.toShortString());
        if(entries.size()>Blueprint.MAX_ENTRIES)throw new IllegalArgumentException("Projekt přesahuje 200 000 požadavků.");
    }
    private static void checkPosition(ServerPlayer player,BlockPos pos){
        if(player.level().isOutsideBuildHeight(pos)||!player.level().getWorldBorder().isWithinBounds(pos))throw new IllegalArgumentException("Šablona přesahuje hranice světa.");
        if(!player.level().hasChunkAt(pos))throw new IllegalArgumentException("Vytvoření projektu vyžaduje načtené chunky; zkrať trasu nebo se přesuň blíže.");
    }
    public static Blueprint selected(ServerPlayer player){var p=store().selected(player.getUUID());if(p==null)throw new IllegalArgumentException("Nejprve /road project create název nebo /road project select název.");return p;}
    public static void select(ServerPlayer player,String name){var p=store().find(player.getUUID(),name);write(()->store().select(player.getUUID(),p.id()));sync(player);RoadEditor.message(player,"Vybrán projekt: "+p.name());}
    public static void delete(ServerPlayer player,String name){var p=store().find(player.getUUID(),name);write(()->store().delete(player.getUUID(),p.id()));sync(player);RoadEditor.message(player,"Projekt odstraněn; postavené bloky zůstaly ve světě.");}
    public static void display(ServerPlayer player,Integer alpha,Boolean shown){var p=selected(player);write(()->store().update(p.display(alpha==null?p.opacity():alpha,shown==null?p.visible():shown)));sync(player);}
    public static void list(ServerPlayer player){
        var all=store().owned(player.getUUID());var selected=store().selected(player.getUUID());
        if(all.isEmpty())RoadEditor.message(player,"Zatím nemáš projekt. Vyber body a použij /road project create název.");
        for(var p:all)RoadEditor.message(player,(selected!=null&&selected.id().equals(p.id())?"→ ":"")+p.name()+" • "+p.dimension()+" • "+p.entries().size()+" požadavků • náhled "+(p.visible()?"zapnut":"skryt")+" • krytí "+p.opacity()+" %");
    }
    public static Status status(ServerLevel level,Blueprint.Entry entry,Set<Block> materials){
        BlockPos pos=pos(entry);boolean loaded=level.hasChunkAt(pos);
        if(!loaded)return Status.UNLOADED;
        BlockState actual=level.getBlockState(pos),expected=state(entry.state());
        return BlueprintProgress.classify(true,entry.clear(),actual.equals(expected),actual.isAir(),actual.canBeReplaced(),materials.contains(actual.getBlock())||!actual.equals(state(entry.original())));
    }
    public static Set<Block> materials(Blueprint project){return MATERIALS.computeIfAbsent(project.id(),id->{Set<Block> blocks=new HashSet<>();for(var e:project.entries())if(!e.clear())blocks.add(state(e.state()).getBlock());blocks.addAll(RoadBlocks.BLOCKS.values());return Set.copyOf(blocks);});}
    public static BlueprintProgress.Summary summary(ServerPlayer player,Blueprint project){
        var level=player.level().getServer().getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.Identifier.parse(project.dimension())));
        var materials=materials(project);
        return BlueprintProgress.count(project,e->level==null?Status.UNLOADED:status(level,e,materials));
    }
    public static void report(ServerPlayer player){var p=selected(player);var s=summary(player,p);RoadEditor.message(player,p.name()+": "+s.complete()+"/"+s.total()+" správně; chybí "+s.missing()+", špatně "+s.wrong()+", překáží "+s.obstructed()+", nenačteno "+s.unloaded()+"; dokončené úseky "+s.completeSections()+"/"+s.sections()+" (16×16 sloupců).");}
    public static void materialList(ServerPlayer player){
        Blueprint p=selected(player);Map<String,Integer> placed=new HashMap<>();var known=materials(p);
        var level=player.level().getServer().getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.Identifier.parse(p.dimension())));
        if(level!=null)for(var e:p.entries())if(!e.clear()&&status(level,e,known)==Status.COMPLETE)placed.merge(e.state().split("\\[",2)[0],1,Integer::sum);
        RoadEditor.message(player,"Materiály „"+p.name()+"“: celkem / zbývá včetně nenačtených míst. Počty jsou blokové pozice, nikoli počty craftů.");
        for(var e:p.materials().entrySet())RoadEditor.message(player,e.getKey()+": "+e.getValue()+" / "+(e.getValue()-placed.getOrDefault(e.getKey(),0)));
    }
    public static void sync(ServerPlayer player){
        if(store==null || !ServerPlayNetworking.canSend(player,BlueprintPackets.Page.TYPE))return;
        var selected=store.selected(player.getUUID());UUID transfer=UUID.randomUUID();List<String> fragments=new ArrayList<>();
        for(var p:store.owned(player.getUUID())){
            if(!p.visible()||p.paused())continue;
            for(int start=0;start<p.entries().size();start+=128){
                var part=p.entries().subList(start,Math.min(start+128,p.entries().size()));
                fragments.add(BlueprintPackets.JSON.toJson(new BlueprintPackets.Fragment(p.id(),p.owner(),p.name(),p.dimension(),p.opacity(),true,selected!=null&&selected.id().equals(p.id()),part,p.viewMask())));
            }
        }
        if(fragments.isEmpty())fragments.add("null");
        ArrayDeque<BlueprintPackets.Page> pages=new ArrayDeque<>();
        for(int i=0;i<fragments.size();i++)pages.add(new BlueprintPackets.Page(transfer,i,fragments.size(),fragments.get(i)));
        TRANSFERS.put(player.getUUID(),pages);SCANS.remove(player.getUUID());
    }
    public static void tick(MinecraftServer server){
        ticks++;
        if(store==null)return;
        int sendBudget=8,scanBudget=8192;
        var players=server.getPlayerList().getPlayers();
        for(int offset=0;offset<players.size();offset++){
            ServerPlayer player=players.get((ticks+offset)%players.size());
            var queue=TRANSFERS.get(player.getUUID());
            for(int n=0;queue!=null&&!queue.isEmpty()&&n<4&&sendBudget>0;n++,sendBudget--)ServerPlayNetworking.send(player,queue.remove());
            if(queue!=null&&queue.isEmpty())TRANSFERS.remove(player.getUUID());
            Blueprint project=store.selected(player.getUUID());if(project==null||project.paused()||!ServerPlayNetworking.canSend(player,BlueprintPackets.Progress.TYPE))continue;
            Scan scan=SCANS.computeIfAbsent(player.getUUID(),id->new Scan(project));
            if(!scan.project.id().equals(project.id())){scan=new Scan(project);SCANS.put(player.getUUID(),scan);}
            if(scan.cursor==project.entries().size()){
                if(ticks%40!=0)continue;scan=new Scan(project);SCANS.put(player.getUUID(),scan);
            }
            var level=server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,net.minecraft.resources.Identifier.parse(project.dimension())));
            Set<Block> materials=materials(project);
            int budget=Math.min(2048,scanBudget);
            while(budget-->0&&scan.cursor<project.entries().size()){
                var e=project.entries().get(scan.cursor++);Status status=level==null?Status.UNLOADED:status(level,e,materials);
                if(!e.clear())scan.targets++;
                if(!e.clear()||status!=Status.COMPLETE)scan.counts[status.ordinal()]++;
                scan.sections.merge(e.position().section(),status==Status.COMPLETE,(a,b)->a&&b);scanBudget--;
            }
            if(scan.cursor==project.entries().size()){
                int[] c=scan.counts;
                var summary=new BlueprintProgress.Summary(scan.targets,c[0],c[1],c[2],c[3],c[4],scan.sections.size(),(int)scan.sections.values().stream().filter(Boolean::booleanValue).count());
                ServerPlayNetworking.send(player,new BlueprintPackets.Progress(project.id(),summary));
            }
        }
    }
    public static BlockPos pos(Blueprint.Entry entry){var p=entry.position();return new BlockPos(p.x(),p.y(),p.z());}
    private interface IO {void run()throws IOException;}
    private static void write(IO action){try{action.run();}catch(IOException e){throw new IllegalArgumentException("Projekt se nepodařilo uložit: "+e.getMessage());}}
    private ManualConstruction(){}
}
