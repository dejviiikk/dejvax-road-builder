package cz.dejvax.roadbuilder.automatic;

import cz.dejvax.roadbuilder.*;
import cz.dejvax.roadbuilder.manual.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import static cz.dejvax.roadbuilder.automatic.AutomaticPlanner.*;

/** All world reads and writes run in bounded server tick slices. Only immutable geometry leaves it. */
public final class AutomaticService {
    private static final Map<UUID,Session> SESSIONS=new LinkedHashMap<>();
    private static final Map<String,Integer> TICKETS=new HashMap<>();
    private static final TicketType LOAD=Registry.register(BuiltInRegistries.TICKET_TYPE,RoadBlocks.id("automatic_scan"),new TicketType(0,TicketType.FLAG_LOADING));
    private static BuildHistory history;private static String error="";private static Transaction transaction;private static int ticks;
    private static final class Session {
        ServerLevel level;int size=512,x,z,cursor,materialCursor;int[] heights;byte[] kinds;long seed;
        cz.dejvax.roadbuilder.road.RoadSettings.Material material=cz.dejvax.roadbuilder.road.RoadSettings.Material.STANDARD;byte[] recognition;
        String phase="idle",message="ready";CompletableFuture<Proposal> planning;Proposal proposal;List<Blueprint.Entry> entries=new ArrayList<>();
        ArrayDeque<AutomaticPackets.Preview> pages=new ArrayDeque<>();Set<ChunkPos> tickets=new HashSet<>();List<ChunkPos> loadQueue=List.of();int loadCursor;CompletableFuture<?> loading;boolean loadApproved;long last;
    }
    private static final class Transaction {
        BuildHistory.Build build;int cursor,conflicts;boolean reverse;String result;
        Transaction(BuildHistory.Build b,boolean reverse,String result){build=b;this.reverse=reverse;this.result=result;cursor=reverse?b.entries().size()-1:0;}
    }
    public static void initialize(){} // Forces ticket registration during mod initialization.
    public static void start(MinecraftServer server){
        reset();try{
            history=new BuildHistory(server.getWorldPath(LevelResource.ROOT).resolve("dejvax-road-builder/automatic-history.json"));
            for(var b:history.all())for(var e:b.entries()){ManualConstruction.state(e.state());ManualConstruction.state(e.original());}
        }catch(IOException|RuntimeException e){history=null;error="storage";org.slf4j.LoggerFactory.getLogger(RoadBuilder.ID).error("Automatic builder disabled; history preserved",e);}
    }
    public static void reset(){for(var s:SESSIONS.values())release(s);SESSIONS.clear();TICKETS.clear();transaction=null;history=null;error="";ticks=0;}
    public static void disconnected(UUID id){Session s=SESSIONS.remove(id);if(s!=null){if(s.planning!=null)s.planning.cancel(false);release(s);}if(transaction!=null&&transaction.build.owner().equals(id)&&!transaction.reverse)rollback();}
    private static Session session(ServerPlayer p){return SESSIONS.computeIfAbsent(p.getUUID(),id->{Session s=new Session();s.level=p.level();return s;});}
    public static boolean allowed(ServerPlayer p){return p.gameMode.getGameModeForPlayer()==GameType.CREATIVE&&(p.level().getServer().isSingleplayerOwner(p.nameAndId())||p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));}
    private static void require(ServerPlayer p){if(!allowed(p))throw new IllegalArgumentException("permission");if(history==null)throw new IllegalArgumentException("storage");}
    public static void open(ServerPlayer p){try{require(p);Session s=session(p);send(p,s,true);}catch(IllegalArgumentException e){p.sendSystemMessage(Component.translatable("roadbuilder.auto."+e.getMessage()));}}
    public static void handle(ServerPlayer p,AutomaticPackets.Action a){
        Session s=session(p);long now=System.nanoTime();if(now-s.last<40_000_000L)return;s.last=now;
        try{
            require(p);
            switch(a.op()){
                case "material"->{idle(s);try{s.material=cz.dejvax.roadbuilder.road.RoadSettings.Material.valueOf(a.id());}catch(RuntimeException e){throw new IllegalArgumentException("invalid");}clearPreview(p,s);s.phase="idle";s.message="ready";s.proposal=null;}
                case "size"->{idle(s);if(!Set.of(128,256,512).contains(a.size()))throw new IllegalArgumentException("invalid");release(s);s.size=a.size();clearPreview(p,s);s.phase="idle";s.proposal=null;s.kinds=null;s.heights=null;s.cursor=0;}
                case "scan","regenerate"->{idle(s);scan(p,s);}
                case "load"->{if(transaction!=null&&!transaction.build.owner().equals(p.getUUID()))throw new IllegalArgumentException("busy");approveLoad(p,s);}
                case "build"->{if(!s.phase.equals("preview")||s.entries.isEmpty()||s.level!=p.level())throw new IllegalArgumentException("invalid");if(transaction!=null)throw new IllegalArgumentException("busy");
                    var b=new BuildHistory.Build(UUID.randomUUID(),p.getUUID(),s.level.dimension().identifier().toString(),"BUILDING",s.entries);history.put(b);transaction=new Transaction(b,false,"BUILT");s.phase="building";s.message="building";
                }
                case "manual"->{if(!s.phase.equals("preview"))throw new IllegalArgumentException("invalid");s.message="manual_hint";send(p,s,false);return;}
                case "undo","redo"->{if(transaction!=null)throw new IllegalArgumentException("busy");
                    var b=history.owned(p.getUUID()).stream().filter(v->v.id().toString().equals(a.id())).findFirst().orElseThrow(()->new IllegalArgumentException("invalid"));
                    if(!b.dimension().equals(p.level().dimension().identifier().toString()))throw new IllegalArgumentException("dimension");
                    boolean undo=a.op().equals("undo");if(undo?!Set.of("BUILT","CONFLICT").contains(b.status()):!b.status().equals("UNDONE"))throw new IllegalArgumentException("invalid");
                    var changed=b.status(undo?"UNDOING":"REDOING");history.put(changed);transaction=new Transaction(changed,undo,undo?"UNDONE":"BUILT");s.message=undo?"undoing":"building";
                }
                case "cancel"->{if(transaction!=null&&transaction.build.owner().equals(p.getUUID())){rollback();s.message="rollback";}else {if(transaction!=null)throw new IllegalArgumentException("busy");if(s.planning!=null)s.planning.cancel(false);release(s);clearPreview(p,s);s.phase="idle";s.message="cancelled";s.proposal=null;}}
                case "refresh","history"->{}
                default->throw new IllegalArgumentException("invalid");
            }
        }catch(IOException e){s.message="storage";}catch(IllegalArgumentException e){s.message=e.getMessage();}
        send(p,s,true);
    }
    private static void idle(Session s){if(transaction!=null)throw new IllegalArgumentException("busy");if(Set.of("scanning","planning","preparing","loading").contains(s.phase))throw new IllegalArgumentException("busy");}
    private static void scan(ServerPlayer p,Session s){
        clearPreview(p,s);release(s);s.level=p.level();s.x=p.blockPosition().getX()-s.size/2;s.z=p.blockPosition().getZ()-s.size/2;
        s.heights=new int[s.size*s.size];s.kinds=new byte[s.heights.length];s.cursor=0;s.materialCursor=0;s.entries=new ArrayList<>();s.proposal=null;s.seed++;s.phase="scanning";s.message="scanning";
    }
    private static boolean ground(BlockState state){return state.is(Blocks.GRASS_BLOCK)||state.is(Blocks.DIRT)||state.is(Blocks.COARSE_DIRT)||state.is(Blocks.ROOTED_DIRT)||state.is(Blocks.PODZOL)||state.is(Blocks.MYCELIUM)||state.is(Blocks.STONE)||state.is(Blocks.DEEPSLATE)||state.is(Blocks.ANDESITE)||state.is(Blocks.DIORITE)||state.is(Blocks.GRANITE)||state.is(Blocks.SAND)||state.is(Blocks.GRAVEL)||state.is(Blocks.RED_SAND)||state.is(Blocks.SNOW_BLOCK);}
    private static boolean road(BlockState state){return RoadBlocks.BLOCKS.containsValue(state.getBlock());}
    private static boolean surfaceGround(BlockState state){
        // Exposed rock could be a player's stone roof/platform. Version 1 leaves it alone.
        return ground(state)&&!state.is(Blocks.STONE)&&!state.is(Blocks.DEEPSLATE)&&!state.is(Blocks.ANDESITE)&&!state.is(Blocks.DIORITE)&&!state.is(Blocks.GRANITE);
    }
    private static boolean vegetation(BlockState state){return state.is(Blocks.SHORT_GRASS)||state.is(Blocks.FERN);}
    private static boolean clearance(ServerLevel level,BlockPos pos){for(int y=1;y<=5;y++){var state=level.getBlockState(pos.above(y));if(!state.isAir()&&!(y==1&&vegetation(state)))return false;}return true;}
    private static byte classify(ServerLevel level,BlockPos pos){
        if(level.isOutsideBuildHeight(pos)||!level.getWorldBorder().isWithinBounds(pos))return OBSTACLE;
        BlockState state=level.getBlockState(pos);if(!state.getFluidState().isEmpty())return WATER;
        if(!clearance(level,pos)||state.hasBlockEntity()||(!surfaceGround(state)&&!road(state)&&!vanillaCandidate(state)))return OBSTACLE;
        // No excavation, filling, tree removal or replacement of manufactured support blocks.
        for(int depth=1;depth<=6;depth++){
            BlockState below=level.getBlockState(pos.below(depth));
            if(below.is(Blocks.BEDROCK))break;
            if(!below.getFluidState().isEmpty()||below.hasBlockEntity()||(!ground(below)&&!road(below)))return OBSTACLE;
        }
        if(vanillaCandidate(state))return UNCERTAIN;
        if(RoadBlocks.carriageway(state))return ROAD;
        if(road(state)&&!state.is(RoadBlocks.BLOCKS.get("curb"))&&!state.is(RoadBlocks.BLOCKS.get("sidewalk_tiles"))&&!state.is(RoadBlocks.BLOCKS.get("shoulder")))return OBSTACLE;
        return FREE;
    }
    private static boolean vanillaCandidate(BlockState state){return state.is(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK))||state.is(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.GRAY));}
    private static void sample(Session s){
        long deadline=System.nanoTime()+2_000_000L;int budget=512;
        while(s.cursor<s.kinds.length&&budget-->0&&System.nanoTime()<deadline){
            int i=s.cursor++,x=s.x+i%s.size,z=s.z+i/s.size;BlockPos pos=new BlockPos(x,0,z);
            // getChunkNow never loads or generates a missing chunk.
            var chunk=s.level.getChunkSource().getChunkNow(x>>4,z>>4);if(chunk==null){s.kinds[i]=UNKNOWN;continue;}
            int y=surfaceHeight(s.level,x,z);pos=new BlockPos(x,y,z);s.heights[i]=y;s.kinds[i]=classify(s.level,pos);
            if(s.kinds[i]==FREE||s.kinds[i]==ROAD){for(var d:Direction.Plane.HORIZONTAL){int ny=surfaceHeight(s.level,x+d.getStepX(),z+d.getStepZ());if(ny!=Integer.MIN_VALUE&&Math.abs(ny-y)>1){s.kinds[i]=STEEP;break;}}}
        }
        if(s.cursor==s.kinds.length){
            s.phase="planning";s.message="planning";int[] heights=s.heights.clone();byte[] kinds=s.kinds.clone();long seed=s.seed;
            int size=s.size,x=s.x,z=s.z;var material=s.material;
            s.planning=CompletableFuture.supplyAsync(()->{VanillaRoadDetector.recognize(size,heights,kinds);return propose(new Terrain(x,z,size,heights,kinds),seed,material);});
            s.recognition=kinds;
        }
    }
    private static int surfaceHeight(ServerLevel level,int x,int z){
        var chunk=level.getChunkSource().getChunkNow(x>>4,z>>4);if(chunk==null)return Integer.MIN_VALUE;
        // 26.3 motion heightmaps use vanilla block tags and can omit mod roads/buildings.
        // WORLD_SURFACE sees every non-air block, including unknown manufactured obstacles.
        int y=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15);
        if(vegetation(level.getBlockState(new BlockPos(x,y,z))))y--;
        return y;
    }
    private static void prepare(Session s){
        int budget=256;while(budget-->0&&s.materialCursor<s.proposal.cells().size()){
            var cell=s.proposal.cells().get(s.materialCursor++);var q=cell.point();BlockPos pos=new BlockPos(q.x(),q.y(),q.z());
            if(s.level.getChunkSource().getChunkNow(q.x()>>4,q.z()>>4)==null){s.entries.clear();s.phase="idle";s.message="changed";release(s);return;}
            byte kind=classify(s.level,pos);int index=(q.z()-s.z)*s.size+q.x()-s.x;
            boolean recognized=kind==UNCERTAIN&&s.kinds[index]==ROAD;
            if(!(kind==FREE||kind==ROAD||recognized)){s.entries.clear();s.phase="idle";s.message="changed";release(s);return;}
            BlockState old=s.level.getBlockState(pos),target=RoadBlocks.carriageway(old)||recognized?old:RoadBlocks.state(cell,SETTINGS);
            BlockState plant=s.level.getBlockState(pos.above());
            if(!recognized&&vegetation(plant))s.entries.add(new Blueprint.Entry(new Blueprint.Position(q.x(),q.y()+1,q.z()),"minecraft:air",Blueprint.Role.CLEARANCE,BlockStateParser.serialize(plant)));
            s.entries.add(new Blueprint.Entry(new Blueprint.Position(q.x(),q.y(),q.z()),BlockStateParser.serialize(target),Blueprint.Role.SURFACE,BlockStateParser.serialize(old)));
            if(s.entries.size()>40000){s.entries.clear();s.phase="idle";s.message="no_route";release(s);return;}
        }
        if(s.materialCursor==s.proposal.cells().size()){s.phase="preview";s.message="preview";queuePreview(s);}
    }
    private static void rollback(){
        if(transaction==null||transaction.reverse)return;
        try{var b=transaction.build.status("ROLLBACK");history.put(b);transaction=new Transaction(b,true,"UNDONE");}catch(IOException e){error="storage";}
    }
    private static ServerLevel level(MinecraftServer server,String id){return server.getLevel(ResourceKey.create(Registries.DIMENSION,Identifier.parse(id)));}
    private static void buildTick(MinecraftServer server){
        if(history==null||!error.isEmpty())return;
        if(transaction==null){
            var interrupted=history.all().stream().filter(b->Set.of("BUILDING","REDOING","UNDOING","ROLLBACK").contains(b.status())).findFirst().orElse(null);
            if(interrupted!=null)transaction=new Transaction(interrupted,true,"UNDONE");else return;
        }
        Transaction t=transaction;var level=level(server,t.build.dimension());if(level==null)return;
        ServerPlayer owner=server.getPlayerList().getPlayer(t.build.owner());
        if(!t.reverse&&(owner==null||!allowed(owner)||owner.level()!=level)){rollback();return;}
        long deadline=System.nanoTime()+2_000_000L;int budget=128;
        while(budget-->0&&t.cursor>=0&&t.cursor<t.build.entries().size()&&System.nanoTime()<deadline){
            var entry=t.build.entries().get(t.cursor);BlockPos pos=ManualConstruction.pos(entry);
            if(level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4)==null){if(owner!=null)session(owner).message="unloaded";if(!t.reverse)rollback();return;}
            BlockState actual=level.getBlockState(pos),before=ManualConstruction.state(entry.original()),after=ManualConstruction.state(entry.state());
            BlockState from=t.reverse?after:before,to=t.reverse?before:after;
            if(!actual.equals(to)){
                if(!actual.equals(from)){if(!t.reverse){rollback();return;}t.conflicts++;}
                else {
                    boolean safe=entry.clear()?vegetation(before)&&(classify(level,pos.below())==FREE||classify(level,pos.below())==ROAD):clearance(level,pos)&&(classify(level,pos)==FREE||classify(level,pos)==ROAD);
                    if(!level.getWorldBorder().isWithinBounds(pos)||level.isOutsideBuildHeight(pos)||(!t.reverse&&(!level.mayInteract(owner,pos)||!safe))){if(!t.reverse){rollback();return;}t.conflicts++;}
                    else if(!level.setBlock(pos,to,3)){if(!t.reverse){rollback();return;}t.conflicts++;}
                }
            }
            t.cursor+=t.reverse?-1:1;
        }
        if(t.cursor<0||t.cursor==t.build.entries().size())try{
            history.put(t.build.status(t.conflicts>0?"CONFLICT":t.result));transaction=null;
            if(owner!=null){Session s=session(owner);s.phase="idle";s.message=t.conflicts>0?"conflict":t.result.equals("BUILT")?"built":"undone";clearPreview(owner,s);release(s);send(owner,s,false);}
        }catch(IOException e){error="storage";if(owner!=null)session(owner).message="storage";}
    }
    private static String ticketKey(Session s,ChunkPos p){return s.level.dimension().identifier()+":"+p.x()+":"+p.z();}
    private static void release(Session s){
        if(s.planning!=null)s.planning.cancel(false);
        for(var p:s.tickets){String key=ticketKey(s,p);int n=TICKETS.getOrDefault(key,1)-1;if(n<=0){TICKETS.remove(key);s.level.getChunkSource().removeTicketWithRadius(LOAD,p,0);}else TICKETS.put(key,n);}
        s.tickets.clear();s.loadApproved=false;s.loadQueue=List.of();s.loading=null;
    }
    private static void approveLoad(ServerPlayer p,Session s){
        if(transaction!=null){if(!transaction.build.dimension().equals(p.level().dimension().identifier().toString()))throw new IllegalArgumentException("dimension");s.level=p.level();s.loadQueue=transaction.build.entries().stream().map(e->new ChunkPos(e.position().x()>>4,e.position().z()>>4)).distinct().toList();}
        else {if(!s.phase.equals("preview")&&!s.phase.equals("idle"))throw new IllegalArgumentException("busy");s.level=p.level();if(s.kinds==null){s.x=p.blockPosition().getX()-s.size/2;s.z=p.blockPosition().getZ()-s.size/2;}List<ChunkPos> chunks=new ArrayList<>();for(int z=s.z>>4;z<=(s.z+s.size-1)>>4;z++)for(int x=s.x>>4;x<=(s.x+s.size-1)>>4;x++)chunks.add(new ChunkPos(x,z));s.loadQueue=chunks;clearPreview(p,s);}
        s.loadCursor=0;s.loadApproved=true;s.phase="loading";s.message="loading";
    }
    private static void loadTick(Session s){
        if(s.loading!=null){if(!s.loading.isDone())return;if(s.loading.isCompletedExceptionally()){s.phase="idle";s.message="unloaded";release(s);return;}s.loading=null;}
        if(s.loadCursor<s.loadQueue.size()){
            ChunkPos p=s.loadQueue.get(s.loadCursor++);if(s.tickets.add(p))TICKETS.merge(ticketKey(s,p),1,Integer::sum);
            s.loading=s.level.getChunkSource().addTicketAndLoadWithRadius(LOAD,p,0);
        }else {s.phase="idle";s.message="loaded";if(transaction==null){s.heights=new int[s.size*s.size];s.kinds=new byte[s.heights.length];s.cursor=0;s.materialCursor=0;s.entries=new ArrayList<>();s.proposal=null;s.seed++;s.phase="scanning";}}
    }
    private static void clearPreview(ServerPlayer p,Session s){s.pages.clear();s.entries=new ArrayList<>();if(ServerPlayNetworking.canSend(p,AutomaticPackets.Preview.TYPE))ServerPlayNetworking.send(p,new AutomaticPackets.Preview(BlueprintPackets.JSON.toJson(new AutomaticPackets.Ghost(s.level.dimension().identifier().toString(),List.of())),true,true));}
    private static void queuePreview(Session s){for(int i=0;i<s.entries.size();i+=128)s.pages.add(new AutomaticPackets.Preview(BlueprintPackets.JSON.toJson(new AutomaticPackets.Ghost(s.level.dimension().identifier().toString(),s.entries.subList(i,Math.min(i+128,s.entries.size())))),i==0,i+128>=s.entries.size()));}
    public static void tick(MinecraftServer server){
        ticks++;buildTick(server);int scanSlots=2;
        var sessions=new ArrayList<>(SESSIONS.entrySet());
        for(int offset=0;offset<sessions.size();offset++){
            var pair=sessions.get((ticks+offset)%sessions.size());
            var p=server.getPlayerList().getPlayer(pair.getKey());Session s=pair.getValue();if(p==null)continue;
            if(!allowed(p)||p.level()!=s.level){if(!s.phase.equals("idle")){release(s);clearPreview(p,s);s.phase="idle";s.message="permission";}continue;}
            try{
                if(s.phase.equals("loading"))loadTick(s);
                else if(s.phase.equals("scanning")&&scanSlots-->0)sample(s);
                else if(s.phase.equals("planning")&&s.planning.isDone()){
                    s.proposal=s.planning.join();s.kinds=s.recognition;s.phase=s.proposal.cells().isEmpty()?"idle":"preparing";s.message=s.proposal.cells().isEmpty()?"no_route":"preparing";
                    if(s.proposal.cells().isEmpty())release(s);
                }else if(s.phase.equals("preparing"))prepare(s);
                if(ServerPlayNetworking.canSend(p,AutomaticPackets.Preview.TYPE))for(int n=0;n<2&&!s.pages.isEmpty();n++)ServerPlayNetworking.send(p,s.pages.remove());
                if(ticks%20==0)send(p,s,false);
            }catch(RuntimeException e){s.phase="idle";s.message="failed";release(s);org.slf4j.LoggerFactory.getLogger(RoadBuilder.ID).error("Automatic planning failed",e);}
        }
    }
    public static AutomaticPackets.State state(ServerPlayer p){
        Session s=session(p);int[] counts=new int[8];byte[] map=new byte[64*64];
        if(s.kinds!=null){
            int[] priority={1,0,6,3,4,2,0,5};Arrays.fill(map,FREE);
            for(int i=0;i<s.kinds.length;i++){byte k=s.kinds[i];counts[k]++;int pixel=(i/s.size*64/s.size)*64+(i%s.size*64/s.size);if(priority[k]>priority[map[pixel]])map[pixel]=k;}
        }
        if(s.proposal!=null&&Set.of("preparing","preview","building").contains(s.phase))for(var cell:s.proposal.cells()){int x=(cell.point().x()-s.x)*64/s.size,z=(cell.point().z()-s.z)*64/s.size;if(x>=0&&z>=0&&x<64&&z<64&&map[z*64+x]!=ROAD)map[z*64+x]=6;}
        List<AutomaticPackets.History> rows=history==null?List.of():history.owned(p.getUUID()).stream().map(b->new AutomaticPackets.History(b.id(),b.status(),b.entries().size(),b.dimension())).toList();
        int progress=s.phase.equals("loading")?s.loadCursor:s.cursor,total=s.phase.equals("loading")?s.loadQueue.size():s.size*s.size;
        if(transaction!=null&&transaction.build.owner().equals(p.getUUID())){progress=transaction.reverse?transaction.build.entries().size()-transaction.cursor-1:transaction.cursor;total=transaction.build.entries().size();}
        return new AutomaticPackets.State(s.size,s.x,s.z,s.phase,error.isEmpty()?s.message:error,progress,total,s.entries.size(),s.proposal==null?0:s.proposal.connectedRoads(),counts,map,rows,s.material.name());
    }
    private static void send(ServerPlayer p,Session s,boolean open){if(ServerPlayNetworking.canSend(p,AutomaticPackets.View.TYPE))ServerPlayNetworking.send(p,new AutomaticPackets.View(BlueprintPackets.JSON.toJson(state(p)),open));}
    private AutomaticService(){}
}
