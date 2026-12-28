package cz.dejvax.roadbuilder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.QuadInstance;
import cz.dejvax.roadbuilder.RoadBlocks;
import cz.dejvax.roadbuilder.manual.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.block.dispatch.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.Shapes;
import java.util.*;
import static cz.dejvax.roadbuilder.manual.BlueprintProgress.Status;

/** Extract world data once, submit immutable model geometry. No client world mutations. */
public final class RoadBuilderClient implements ClientModInitializer {
    private record Project(Blueprint blueprint,boolean selected,Map<Long,List<Blueprint.Entry>> chunks,Set<Block> materials) {}
    private record Ghost(BlockPos pos,List<BakedQuad> quads,Status status,int color,float alpha,int[] tints) {}
    private static final RenderStateDataKey<List<Ghost>> FRAME=RenderStateDataKey.create(()->"road_builder_blueprints");
    private static final Map<UUID,Project> PROJECTS=new LinkedHashMap<>();
    private static Project automatic;
    public static void automaticPreview(String dimension,List<Blueprint.Entry> entries){
        if(entries.isEmpty()){automatic=null;return;}
        var p=new Blueprint(new UUID(0,5),new UUID(0,5),"Automatic Road Builder",dimension,40,true,entries).filter(15);
        Map<Long,List<Blueprint.Entry>> chunks=new HashMap<>();Set<Block> materials=new HashSet<>();
        for(var e:entries){chunks.computeIfAbsent(chunkKey(e.position().x()>>4,e.position().z()>>4),id->new ArrayList<>()).add(e);materials.add(state(e.state()).getBlock());}
        automatic=new Project(p,true,chunks,materials);
    }
    private static final Map<UUID,BlueprintProgress.Summary> PROGRESS=new HashMap<>();
    private static final Map<String,BlockState> STATES=new HashMap<>();
    private static final Map<BlockState,List<BakedQuad>> MODELS=new HashMap<>();
    private static Object modelSet;
    private static UUID transfer;
    private static int nextPage,totalPages,receivedEntries;
    private static final Map<UUID,List<Blueprint.Entry>> INCOMING=new LinkedHashMap<>();
    private static final Map<UUID,BlueprintPackets.Fragment> HEADERS=new LinkedHashMap<>();
    private static String looked="",notice="";
    public static long renderedFrames;
    public static int lastGhostCount;
    public static int lastOutlineCount;
    public static int projectCount(){return PROJECTS.size();}
    public static String lookedInfo(){return looked;}
    @Override public void onInitializeClient(){
        ClientUpdateChecker.initialize();
        StudioScreen.register();
        AutomaticScreen.register();
        ClientPlayNetworking.registerGlobalReceiver(BlueprintPackets.Page.TYPE,(packet,context)->accept(packet));
        ClientPlayNetworking.registerGlobalReceiver(BlueprintPackets.Progress.TYPE,(packet,context)->PROGRESS.put(packet.project(),packet.summary()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->clear());
        LevelExtractionEvents.END_EXTRACTION.register(this::extract);
        LevelRenderEvents.COLLECT_SUBMITS.register(this::submit);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,RoadBlocks.id("manual_construction"),(graphics,delta)->hud(graphics));
    }
    private static void clear(){PROJECTS.clear();PROGRESS.clear();STATES.clear();MODELS.clear();INCOMING.clear();HEADERS.clear();transfer=null;looked="";notice="";StudioScreen.state=null;}
    public static void accept(BlueprintPackets.Page packet){
        if(packet.index()==0){
            transfer=packet.transfer();nextPage=0;totalPages=packet.total();receivedEntries=0;INCOMING.clear();HEADERS.clear();
            if(totalPages<1||totalPages>4000){notice="Projekt je příliš velký pro synchronizaci.";return;}
            notice="Načítám uložené projekty…";PROJECTS.clear();PROGRESS.clear();
        }
        if(!packet.transfer().equals(transfer)||packet.index()!=nextPage||packet.total()!=totalPages)return;
        try{
            var fragment=BlueprintPackets.JSON.fromJson(packet.json(),BlueprintPackets.Fragment.class);
            if(fragment!=null){
                receivedEntries+=fragment.entries().size();if(receivedEntries>500_000||HEADERS.size()>16)throw new IllegalArgumentException("Limit synchronizace.");
                HEADERS.put(fragment.id(),fragment);INCOMING.computeIfAbsent(fragment.id(),id->new ArrayList<>()).addAll(fragment.entries());
            }
            nextPage++;
            if(nextPage==totalPages){
                for(var entry:HEADERS.entrySet()){
                    var h=entry.getValue();var p=new Blueprint(h.id(),h.owner(),h.name(),h.dimension(),h.opacity(),h.visible(),INCOMING.get(entry.getKey()),null,false,h.viewMask());
                    Map<Long,List<Blueprint.Entry>> chunks=new HashMap<>();Set<Block> materials=new HashSet<>(RoadBlocks.BLOCKS.values());
                    for(var e:p.entries()){
                        chunks.computeIfAbsent(chunkKey(e.position().x()>>4,e.position().z()>>4),id->new ArrayList<>()).add(e);
                        if(!e.clear())materials.add(state(e.state()).getBlock());
                    }
                    PROJECTS.put(p.id(),new Project(p,h.selected(),chunks,materials));
                }
                INCOMING.clear();HEADERS.clear();notice="";
            }
        }catch(RuntimeException e){INCOMING.clear();HEADERS.clear();PROJECTS.clear();notice="Šablonu nelze načíst: "+e.getMessage();}
    }
    private static BlockState state(String value){
        return STATES.computeIfAbsent(value,key->{
            try{return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK,key,false).blockState();}
            catch(Exception e){throw new IllegalArgumentException("Neznámý blok: "+key);}
        });
    }
    private static List<BakedQuad> model(BlockState state){
        return MODELS.computeIfAbsent(state,key->{
            BlockStateModel model=Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(key);
            List<BlockStateModelPart> parts=new ArrayList<>();model.collectParts(RandomSource.create(42),parts);
            List<BakedQuad> quads=new ArrayList<>();
            for(var part:parts){quads.addAll(part.getQuads(null));for(Direction direction:Direction.values())quads.addAll(part.getQuads(direction));}
            return List.copyOf(quads);
        });
    }
    private void extract(LevelExtractionContext context){
        Minecraft mc=Minecraft.getInstance();var level=context.level();
        Object current=mc.getModelManager().getBlockStateModelSet();if(current!=modelSet){modelSet=current;MODELS.clear();}
        List<Ghost> ghosts=new ArrayList<>();looked="";
        Vec3 camera=context.levelState().cameraRenderState.pos;
        Vec3 start=mc.player==null?camera:mc.player.getEyePosition();
        Vec3 end=mc.player==null?start:start.add(mc.player.getLookAngle().scale(8));
        double closest=Double.POSITIVE_INFINITY;
        String dimension=level.dimension().identifier().toString();
        int cx=(int)Math.floor(camera.x)>>4,cz=(int)Math.floor(camera.z)>>4;
        List<Project> visibleProjects=automatic!=null?List.of(automatic):PROJECTS.values().stream().filter(Project::selected).toList();
        for(Project project:visibleProjects){
            Blueprint p=project.blueprint;if(!p.visible()||!p.dimension().equals(dimension))continue;
            for(int x=cx-4;x<=cx+4;x++)for(int z=cz-4;z<=cz+4;z++){
                var entries=project.chunks.get(chunkKey(x,z));if(entries==null)continue;
                for(var entry:entries){
                    BlockPos pos=new BlockPos(entry.position().x(),entry.position().y(),entry.position().z());
                    if(pos.distToCenterSqr(camera)>64*64||!level.hasChunkAt(pos))continue;
                    BlockState expected=state(entry.state()),actual=level.getBlockState(pos);
                    Status status=BlueprintProgress.classify(true,entry.clear(),actual.equals(expected),actual.isAir(),actual.canBeReplaced(),project.materials.contains(actual.getBlock())||!actual.equals(state(entry.original())));
                    // Existing terrain is the expected support for an automatic surface, not a conflict.
                    if(project==automatic){if(entry.clear()||actual.equals(expected))continue;status=Status.MISSING;}
                    if(!entry.clear()||status==Status.OBSTRUCTED){
                        Optional<Vec3> hit=new AABB(pos).clip(start,end);
                        if(hit.isPresent()&&hit.get().distanceToSqr(start)<closest){
                            closest=hit.get().distanceToSqr(start);
                            looked=p.name()+" • "+pos.toShortString()+" • "+label(status)+"\nPožadováno: "+entry.state()+"\nVe světě: "+BlockStateParser.serialize(actual);
                        }
                    }
                    int bit=switch(status){case COMPLETE->1;case MISSING->2;case WRONG->4;case OBSTRUCTED->8;case UNLOADED->0;};
                    if(entry.clear()&&status==Status.COMPLETE||((p.viewMask()&1)==0&&(p.viewMask()&bit)==0))continue;
                    if(!context.levelState().cameraRenderState.cullFrustum.isVisible(new AABB(pos)))continue;
                    int color=status==Status.COMPLETE?0x55aaff:status==Status.WRONG?0xffa52f:status==Status.OBSTRUCTED?0xff4545:0xffffff;
                    int[] tints=mc.getBlockColors().getTintSources(expected).stream().mapToInt(tint->tint.color(expected)).toArray();
                    ghosts.add(new Ghost(pos,entry.clear()?List.of():model(expected),status,color,p.opacity()/100f,tints));
                }
            }
        }
        context.levelState().setData(FRAME,List.copyOf(ghosts));lastGhostCount=ghosts.size();lastOutlineCount=(int)ghosts.stream().filter(g->g.status==Status.WRONG||g.status==Status.OBSTRUCTED).count();
        if(looked.isEmpty()&&mc.hitResult instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK){
            BlockState actual=level.getBlockState(hit.getBlockPos());
            looked="Blok: "+BlockStateParser.serialize(actual)+" • "+hit.getBlockPos().toShortString();
        }
    }
    private void submit(LevelRenderContext context){
        var ghosts=context.levelState().getDataOrDefault(FRAME,List.of());if(ghosts.isEmpty())return;
        renderedFrames++;
        Vec3 camera=context.levelState().cameraRenderState.pos;
        PoseStack pose=context.poseStack();
        for(Ghost ghost:ghosts){
            pose.pushPose();pose.translate(ghost.pos.getX()-camera.x,ghost.pos.getY()-camera.y,ghost.pos.getZ()-camera.z);
            // Slightly inflate the model so wrong/obstructing blocks do not hide its boundary.
            pose.translate(-0.002,-0.002,-0.002);pose.scale(1.004f,1.004f,1.004f);
            if(!ghost.quads.isEmpty())context.submitNodeCollector().submitCustomGeometry(pose,RenderTypes.translucentMovingBlock(),(matrix,buffer)->drawModel(matrix,buffer,ghost));
            if(ghost.status==Status.WRONG||ghost.status==Status.OBSTRUCTED)
                context.submitNodeCollector().submitShapeOutline(pose,Shapes.block(),RenderTypes.linesTranslucentNoDepthWrite(),0xff000000|ghost.color,2.0f,true);
            pose.popPose();
        }
    }
    private static void drawModel(PoseStack.Pose pose,VertexConsumer buffer,Ghost ghost){
        QuadInstance instance=new QuadInstance();
        int alpha=(int)(ghost.alpha*255);
        instance.setLightCoords(LightCoordsUtil.FULL_BRIGHT);instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
        for(BakedQuad quad:ghost.quads){
            int index=quad.materialInfo().tintIndex(),tint=index>=0&&index<ghost.tints.length?ghost.tints[index]:0xffffff;
            int r=((tint>>16)&255)*((ghost.color>>16)&255)/255,g=((tint>>8)&255)*((ghost.color>>8)&255)/255,b=(tint&255)*(ghost.color&255)/255;
            instance.setColor((alpha<<24)|(r<<16)|(g<<8)|b);buffer.putBakedQuad(pose,quad,instance);
        }
    }
    private static String label(Status s){return switch(s){case COMPLETE->"HOTOVO";case MISSING->"CHYBÍ";case WRONG->"NESPRÁVNÝ BLOK / NATOČENÍ";case OBSTRUCTED->"PŘEKÁŽKA";case UNLOADED->"NENAČTENO";};}
    private static long chunkKey(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
    private static void hud(GuiGraphicsExtractor graphics){
        Minecraft mc=Minecraft.getInstance();if(mc.level==null)return;
        String picking=StudioScreen.state==null?"":StudioScreen.state.picking();
        if(PROJECTS.isEmpty()&&notice.isEmpty()&&picking.isEmpty())return;
        int width=Math.min(440,graphics.guiWidth()-16),y=8;
        List<String> lines=new ArrayList<>();
        if(!picking.isEmpty())lines.add("Road Design Tool: "+picking+" • pravé tlačítko na blok; Shift + pravé = menu");
        if(!notice.isEmpty())lines.add(notice);
        for(Project p:PROJECTS.values())if(p.selected){
            lines.add("Road Builder • "+p.blueprint.name()+" • krytí "+p.blueprint.opacity()+" %");
            var s=PROGRESS.get(p.blueprint.id());
            if(s==null)lines.add("Počítám dokončení…");
            else{
                lines.add("Hotovo "+s.complete()+"/"+s.total()+" • úseky "+s.completeSections()+"/"+s.sections());
                lines.add("Chybí "+s.missing()+" • špatně "+s.wrong()+" • překáží "+s.obstructed()+" • nenačteno "+s.unloaded());
            }
        }
        if(!looked.isEmpty())lines.addAll(Arrays.asList(looked.split("\n")));
        lines.add("/road project materials • /road project opacity 40");
        graphics.fill(4,4,width+12,12+lines.size()*11,0xb0182028);
        for(String line:lines){String clipped=mc.font.plainSubstrByWidth(line,width);graphics.text(mc.font,clipped,8,y,0xffeeeeee);y+=11;}
    }
}
