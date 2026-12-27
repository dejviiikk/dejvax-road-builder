package cz.dejvax.roadbuilder.studio;

import cz.dejvax.roadbuilder.*;
import cz.dejvax.roadbuilder.manual.*;
import cz.dejvax.roadbuilder.road.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** All geometry, ownership and palette validation happen on the server. No world writes. */
public final class StudioService {
    private static final class Draft {UUID editing;String name="Nova silnice",picking="";boolean end;Map<String,String> replacements=new HashMap<>();long last;}
    private static final Map<UUID,Draft> DRAFTS=new HashMap<>();
    private static Draft draft(ServerPlayer p){return DRAFTS.computeIfAbsent(p.getUUID(),id->new Draft());}
    public static void disconnected(UUID id){DRAFTS.remove(id);RoadEditor.disconnected(id);}
    public static void reset(){DRAFTS.clear();}
    private static Blueprint owned(ServerPlayer p,String id){return ManualConstruction.store().owned(p.getUUID()).stream().filter(x->x.id().toString().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Projekt nebyl nalezen."));}
    public static void open(ServerPlayer p){try{draft(p).picking="";send(p,true,"");}catch(IllegalArgumentException e){RoadEditor.message(p,e.getMessage());}}
    public static void handle(ServerPlayer p,StudioPackets.Action a){
        Draft d=draft(p);long now=System.nanoTime();if(now-d.last<25_000_000L)return;d.last=now;
        try{
            RoadEditor.requirePlanner(p);var s=RoadEditor.session(p);boolean open=true;String message="";
            switch(a.op()){
                case "refresh"->{}
                case "new"->{RoadEditor.clear(p);ManualConstruction.resetPalette(p);d.editing=null;d.name="Nova silnice";d.end=false;d.replacements.clear();d.picking="";}
                case "edit"->{var project=owned(p,a.id());if(!project.dimension().equals(p.level().dimension().identifier().toString()))throw new IllegalArgumentException("Přejdi do dimenze projektu: "+project.dimension());ManualConstruction.select(p,project.name());RoadEditor.clear(p);d.editing=project.id();d.name=project.name();d.replacements.clear();d.picking="";d.end=false;ManualConstruction.resetPalette(p);if(project.design()!=null){var routes=project.design().routes();var route=routes.getLast();s.staged.addAll(routes.subList(0,routes.size()-1));s.points.addAll(route.points());s.settings=route.settings();s.options=route.options();d.end=s.points.size()>1;ManualConstruction.restorePalette(p,project.design().palette());}}
                case "select"->ManualConstruction.select(p,owned(p,a.id()).name());
                case "rename"->{var project=owned(p,a.id());ManualConstruction.update(p,project.rename(a.value()));if(project.id().equals(d.editing))d.name=a.value();}
                case "pause"->{var project=owned(p,a.id());ManualConstruction.update(p,project.pause(!project.paused()));}
                case "delete"->ManualConstruction.delete(p,owned(p,a.id()).name());
                case "filter"->{var project=owned(p,a.id());ManualConstruction.update(p,project.filter(project.viewMask()^Integer.parseInt(a.value())));}
                case "opacity"->{var project=owned(p,a.id());ManualConstruction.update(p,project.display(Integer.parseInt(a.value()),project.visible()));}
                case "visible"->{var project=owned(p,a.id());ManualConstruction.update(p,project.display(project.opacity(),!project.visible()));}
                case "name"->d.name=a.value();
                case "pick"->{if(!Set.of("start","end","waypoint").contains(a.value()))throw new IllegalArgumentException("Neplatný bod.");if(d.editing!=null&&owned(p,d.editing.toString()).design()==null)throw new IllegalArgumentException("Starší plán zachovává přesné pozice; novou trasu vytvoř jako nový plán.");if(!p.getInventory().contains(new ItemStack(RoadBlocks.TOOL))&&!p.getInventory().add(new ItemStack(RoadBlocks.TOOL)))throw new IllegalArgumentException("Uvolni místo v inventáři pro nástroj.");d.picking=a.value();open=false;message="Road Design Tool: "+d.picking+". Pravé tlačítko na blok; Shift + pravé otevře Studio.";RoadEditor.message(p,message);}
                case "dimension"->{int v=Integer.parseInt(a.value());var r=s.settings;s.settings=new RoadSettings(a.key().equals("width")?v:r.width(),a.key().equals("lanes")?v:r.lanes(),a.key().equals("sidewalk")?v:r.sidewalk(),r.material(),r.marking(),a.key().equals("curbs")?v:r.curbs());}
                case "preset"->s.settings=RoadSettings.preset(a.value());
                case "marking"->{var r=s.settings;s.settings=new RoadSettings(r.width(),r.lanes(),r.sidewalk(),r.material(),RoadSettings.Marking.valueOf(a.value()),r.curbs());}
                case "option"->{if(a.key().equals("mode"))s.options=s.options.mode(RoadOptions.Mode.valueOf(a.value()));else s.options=s.options.with(a.key(),Integer.parseInt(a.value()));}
                case "palette"->{if(!Set.of("asphalt","white","yellow","curb","sidewalk","shoulder","drain","crosswalk","stop","arrow","island","median","foundation").contains(a.key()))throw new IllegalArgumentException("Neplatný materiál.");ManualConstruction.palette(p,a.key(),ManualConstruction.state(a.value()));}
                case "replace"->{ManualConstruction.palette(p,"asphalt",ManualConstruction.state(a.value()));d.replacements.put(a.key(),a.value());}
                case "save"->{d.name=a.value();Blueprint old=d.editing==null?null:owned(p,d.editing.toString());Blueprint saved;
                    if(old!=null&&old.design()==null){var entries=old.entries().stream().map(e->new Blueprint.Entry(e.position(),e.clear()?e.state():d.replacements.getOrDefault(e.state().split("\\[",2)[0],e.state()),e.role(),e.original())).toList();saved=new Blueprint(old.id(),old.owner(),d.name,old.dimension(),old.opacity(),old.visible(),entries,null,old.paused(),old.viewMask());ManualConstruction.update(p,saved);}
                    else saved=ManualConstruction.save(p,d.name,old);d.editing=saved.id();message="Plán uložen. Pokládej bloky ručně podle náhledu.";}
                default->throw new IllegalArgumentException("Neznámá akce.");
            }
            send(p,open,message);
        }catch(IllegalArgumentException e){send(p,true,e.getMessage());}
    }
    public static void click(ServerPlayer p,BlockPos pos){
        Draft d=draft(p);if(p.isShiftKeyDown()||d.picking.isEmpty()){d.picking="";open(p);return;}
        try{var s=RoadEditor.session(p);if(d.picking.equals("start")){if(s.points.isEmpty())RoadEditor.addPoint(p,pos);else s.points.set(0,new RoadPlanner.Point(pos.getX(),pos.getY(),pos.getZ()));d.picking="end";}
            else if(d.picking.equals("end")){if(s.points.isEmpty())throw new IllegalArgumentException("Nejdřív vyber začátek.");var old=d.end?s.points.removeLast():null;try{RoadEditor.addPoint(p,pos);}catch(IllegalArgumentException e){if(old!=null)s.points.add(old);throw e;}d.end=true;d.picking="";}
            else {if(!d.end)throw new IllegalArgumentException("Nejdřív vyber začátek a konec.");if(s.points.size()>=16)throw new IllegalArgumentException("Nejvýše 16 bodů.");var end=s.points.removeLast();try{RoadEditor.addPoint(p,pos);}finally{s.points.add(end);}}
            send(p,d.picking.isEmpty(),"Bod uložen: "+pos.toShortString());
        }catch(IllegalArgumentException e){RoadEditor.message(p,e.getMessage());}
    }
    private static void send(ServerPlayer p,boolean open,String message){
        if(!ServerPlayNetworking.canSend(p,StudioPackets.View.TYPE))return;
        var all=ManualConstruction.store().owned(p.getUUID());var selected=ManualConstruction.store().selected(p.getUUID());Draft d=draft(p);var s=RoadEditor.session(p);
        var edited=all.stream().filter(x->x.id().equals(d.editing)).findFirst().orElse(null);if(d.editing!=null&&edited==null)d.editing=null;
        var target=selected;List<StudioPackets.Material> materials=new ArrayList<>();BlueprintProgress.Summary progress=null;
        if(target!=null){progress=ManualConstruction.summary(p,target);Map<String,Integer> placed=new HashMap<>();if(target.dimension().equals(p.level().dimension().identifier().toString()))for(var e:target.entries())if(!e.clear()&&ManualConstruction.status(p.level(),e,ManualConstruction.materials(target))==BlueprintProgress.Status.COMPLETE)placed.merge(e.state().split("\\[",2)[0],1,Integer::sum);for(var e:target.materials().entrySet())materials.add(new StudioPackets.Material(e.getKey(),e.getValue(),e.getValue()-placed.getOrDefault(e.getKey(),0)));}
        var state=new StudioPackets.State(all.stream().map(x->new StudioPackets.Row(x.id(),x.name(),x.paused(),x.visible(),x.viewMask(),x.opacity(),x.design()==null)).toList(),selected==null?null:selected.id(),d.editing,d.name,List.copyOf(s.points),s.settings,s.options,ManualConstruction.palette(p),edited!=null&&edited.design()==null,d.picking,message,progress,materials);
        ServerPlayNetworking.send(p,new StudioPackets.View(BlueprintPackets.JSON.toJson(state),open));
    }
    private StudioService(){}
}
