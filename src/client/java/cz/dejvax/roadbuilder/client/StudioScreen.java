package cz.dejvax.roadbuilder.client;

import cz.dejvax.roadbuilder.manual.BlueprintPackets;
import cz.dejvax.roadbuilder.studio.StudioPackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import java.util.*;

/** Paged native UI remains usable at Minecraft's smallest supported GUI resolution. */
public final class StudioScreen extends Screen {
    public static StudioPackets.State state;
    private String tab="projects",role="asphalt",search="",name="",replace="";
    private int page,materialPage;
    private UUID selected;
    private EditBox nameBox,searchBox;
    private final List<String> lines=new ArrayList<>();
    private final List<Block> icons=new ArrayList<>();
    private boolean confirm;
    public StudioScreen(){super(Component.literal("Road Building Studio"));if(state!=null){selected=state.selected();name=state.name();}}
    public static void register(){ClientPlayNetworking.registerGlobalReceiver(StudioPackets.View.TYPE,(packet,context)->{
        state=BlueprintPackets.JSON.fromJson(packet.json(),StudioPackets.State.class);
        var mc=Minecraft.getInstance();if(mc.gui.screen() instanceof StudioScreen screen){if(screen.nameBox!=null)screen.name=screen.nameBox.getValue();screen.selected=state.selected();screen.rebuildWidgets();}
        else if(packet.open())mc.gui.setScreen(new StudioScreen());
    });}
    public static void action(String op,UUID id,String key,String value){ClientPlayNetworking.send(new StudioPackets.Action(op,id==null?"":id.toString(),key,value));}
    private void send(String op,String key,String value){action(op,selected,key,value);}
    private void button(String text,int x,int y,int w,Runnable run){addRenderableWidget(Button.builder(Component.literal(text),b->run.run()).bounds(x,y,w,20).build());}
    private void nav(String value){if(nameBox!=null)name=nameBox.getValue();tab=value;page=0;confirm=false;rebuildWidgets();}
    private StudioPackets.Row row(){return state.projects().stream().filter(p->p.id().equals(selected)).findFirst().orElse(null);}
    @Override protected void init(){
        lines.clear();icons.clear();nameBox=null;searchBox=null;if(state==null)return;
        int x=12,w=width-24,col=(w-8)/3,y=60;
        button("Projekty",x,30,col,()->nav("projects"));button("Návrh",x+col+4,30,col,()->nav("design"));button("Materiál / postup",x+2*(col+4),30,col,()->{send("refresh","","");nav("progress");});
        switch(tab){
            case "projects"->{
                int count=Math.max(1,(height-170)/23);int start=page*count;
                for(int i=start;i<Math.min(start+count,state.projects().size());i++){
                    var p=state.projects().get(i);String label=(p.id().equals(selected)?"> ":"")+p.name()+(p.paused()?" [pauza]":"");
                    button(label,x,y,w,()->{selected=p.id();send("select","","");});y+=23;
                }
                button("<",x,height-108,30,()->{page=Math.max(0,page-1);rebuildWidgets();});button(">",x+34,height-108,30,()->{if((page+1)*count<state.projects().size())page++;rebuildWidgets();});
                button("Nový plán",x+70,height-108,100,()->{action("new",null,"","");name="Nova silnice";nav("design");});
                var p=row();if(p!=null){
                    button("Upravit",x,height-84,col,()->{name=p.name();send("edit","","");nav("design");});button(p.paused()?"Pokračovat":"Pozastavit",x+col+4,height-84,col,()->send("pause","",""));
                    button(confirm?"Potvrdit smazání":"Odstranit",x+2*(col+4),height-84,col,()->{if(confirm){send("delete","","");confirm=false;}else{confirm=true;rebuildWidgets();}});
                    button("Přejmenovat",x,height-60,100,()->nav("rename"));
                    button(p.visible()?"Skrýt náhled":"Zobrazit náhled",x+104,height-60,w-104,()->send("visible","",""));
                }
            }
            case "rename"->{nameBox=addRenderableWidget(new EditBox(font,x,y,w,20,Component.literal("Název")));nameBox.setMaxLength(48);nameBox.setValue(row()==null?name:row().name());button("Uložit název",x,y+26,w,()->{send("rename","",nameBox.getValue());nav("projects");});}
            case "design"->{
                nameBox=addRenderableWidget(new EditBox(font,x,y,w-100,20,Component.literal("Název plánu")));nameBox.setMaxLength(48);nameBox.setValue(name);button("Uložit plán",width-108,y,96,()->{name=nameBox.getValue();action("save",state.editing(),"",name);});y+=26;
                button("Trasa ("+state.points().size()+" bodů)",x,y,col,()->nav("route"));button("Šířky",x+col+4,y,col,()->nav("widths"));button("Materiály",x+2*(col+4),y,col,()->nav("palette"));y+=26;
                button("Zatáčky / sklony / typ",x,y,w,()->nav("options"));
                lines.add(state.legacy()?"Starší plán: přesné pozice zůstávají zachovány.":"Vyber trasu, nastav rozměry a ulož šablonu.");lines.add("Silnici stavíš ručně. Studio ukazuje potřebné bloky.");
            }
            case "route"->{button("Začátek",x,y,col,()->pick("start"));button("Konec",x+col+4,y,col,()->pick("end"));button("Průjezdní bod",x+2*(col+4),y,col,()->pick("waypoint"));
                lines.add("Pravým tlačítkem na blok vybereš jeho pozici.");lines.add("Průjezdní body se vkládají před konec trasy.");for(var p:state.points())if(lines.size()<7)lines.add(p.x()+", "+p.y()+", "+p.z());}
            case "widths"->{var r=state.settings();step("Vozovka","dimension","width",r.width(),x,y,w);step("Jízdní pruhy","dimension","lanes",r.lanes(),x,y+24,w);step("Chodník na straně","dimension","sidewalk",r.sidewalk(),x,y+48,w);step("Obruba na straně","dimension","curbs",r.curbs(),x,y+72,w);button("Typ ulice / značení",x,height-68,w,()->nav("presets"));}
            case "presets"->{String[] keys={"village","one_way","city","two_lane","residential"};String[] labels={"Vesnická","Jednosměrka","Městská","Dvouproudá","Obytná"};for(int i=0;i<keys.length;i++){String key=keys[i];button(labels[i],x+i%3*(col+4),y+i/3*24,col,()->send("preset","",key));}var markings=cz.dejvax.roadbuilder.road.RoadSettings.Marking.values();button("Značení: "+state.settings().marking(),x,y+56,w,()->send("marking","",markings[(state.settings().marking().ordinal()+1)%markings.length].name()));}
            case "options"->{var o=state.options();String[] keys={"curve","max_grade","slope","end_width","median","radius","foundation"};String[] labels={"Poloměr zatáčky","Max. sklon %","Sklon %","Koncová šířka (0 = stejná)","Dělicí pás","Poloměr kruháče","Hloubka podloží"};int[] values={o.curveRadius(),o.maxGrade(),o.slope(),o.endWidth(),o.median(),o.roundaboutRadius(),o.foundationDepth()};int start=page*3;for(int i=start;i<Math.min(start+3,keys.length);i++)step(labels[i],"option",keys[i],values[i],x,y+(i-start)*24,w);
                button("Typ: "+o.mode(),x,height-68,w/2-2,()->{var modes=cz.dejvax.roadbuilder.road.RoadOptions.Mode.values();send("option","mode",modes[(o.mode().ordinal()+1)%modes.length].name());});button("Další nastavení",x+w/2+2,height-68,w/2-2,()->{page=(page+1)%4;rebuildWidgets();});
                if(page==3){button("Přechody: "+o.crossings(),x,y,w,()->send("option","crossings",o.crossings()?"0":"1"));button("Odbočovací pruhy: "+o.turnLanes(),x,y+24,w,()->send("option","turn_lanes",o.turnLanes()?"0":"1"));button("Ostrůvky: "+o.islands(),x,y+48,w,()->send("option","islands",o.islands()?"0":"1"));}}
            case "palette"->{String[] roles={"asphalt","curb","sidewalk","white","yellow","shoulder","drain","crosswalk","stop","arrow","island","median","foundation"};int start=page*6;for(int i=start;i<Math.min(start+6,roles.length);i++){String r=roles[i];button(roleName(r),x+(i-start)%2*(w/2+2),y+(i-start)/2*24,w/2-2,()->{role=r;replace="";search="";materialPage=0;nav("picker");});}button("Další materiály",x,y+76,w,()->{page=(page+1)%3;rebuildWidgets();});}
            case "picker"->{
                searchBox=addRenderableWidget(new EditBox(font,x,y,w,20,Component.literal("Hledat blok")));searchBox.setValue(search);searchBox.setResponder(v->{if(!v.equals(search)){search=v;materialPage=0;rebuildWidgets();if(searchBox!=null){setFocused(searchBox);searchBox.setCursorPosition(search.length());}}});
                var blocks=BuiltInRegistries.BLOCK.stream().filter(b->{var s=b.defaultBlockState();return !s.isAir()&&!s.hasBlockEntity()&&s.getFluidState().isEmpty()&&b.asItem()!=Items.AIR;}).filter(b->BuiltInRegistries.BLOCK.getKey(b).toString().contains(search.toLowerCase(Locale.ROOT))||b.getName().getString().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();
                int columns=Math.max(4,w/36),rows=Math.max(1,(height-151)/24),count=columns*rows,start=materialPage*count;
                for(int i=start;i<Math.min(start+count,blocks.size());i++){Block b=blocks.get(i);int bx=x+(i-start)%columns*36,by=y+26+(i-start)/columns*24;icons.add(b);var button=addRenderableWidget(Button.builder(Component.literal(""),z->{send(replace.isEmpty()?"palette":"replace",replace.isEmpty()?role:replace,BuiltInRegistries.BLOCK.getKey(b).toString());nav(replace.isEmpty()?"palette":"progress");}).bounds(bx,by,32,22).build());button.setTooltip(Tooltip.create(Component.literal(BuiltInRegistries.BLOCK.getKey(b).toString())));}
                button("<",x,height-62,40,()->{materialPage=Math.max(0,materialPage-1);rebuildWidgets();});button((materialPage+1)+" / "+Math.max(1,(blocks.size()+count-1)/count),x+44,height-62,w-88,()->{});button(">",width-52,height-62,40,()->{if((materialPage+1)*count<blocks.size())materialPage++;rebuildWidgets();});
            }
            case "progress"->{var p=row();if(p!=null){
                button("Plán "+((p.mask()&1)!=0?"✓":"–"),x,y,col,()->send("filter","","1"));button("Chybí "+((p.mask()&2)!=0?"✓":"–"),x+col+4,y,col,()->send("filter","","2"));button("Chybné "+((p.mask()&12)!=0?"✓":"–"),x+2*(col+4),y,col,()->send("filter","","12"));
                var s=state.progress();if(s!=null)lines.add("Hotovo "+s.complete()+" / "+s.total()+"; chybí "+s.missing()+"; chybné "+s.wrong()+"; překážky "+s.obstructed());
                int count=Math.max(1,(height-178)/22),start=page*count;
                for(int i=start;i<Math.min(start+count,state.materials().size());i++){var m=state.materials().get(i);Block block=BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse(m.block()));String label=block.getName().getString()+"  "+m.remaining()+" / "+m.total();button(label,x,y+44+(i-start)*22,w,()->{if(p.legacy()){if(!p.id().equals(state.editing())){name=p.name();send("edit","","");}replace=m.block();search="";materialPage=0;nav("picker");}});}
                button("<",x,height-68,32,()->{page=Math.max(0,page-1);rebuildWidgets();});button(">",x+36,height-68,32,()->{if((page+1)*count<state.materials().size())page++;rebuildWidgets();});
                button("Krytí "+p.opacity()+" %",x+72,height-68,w-72,()->send("opacity","",Integer.toString(p.opacity()>=90?5:Math.min(90,p.opacity()+5))));
            }}
        }
        if(!tab.equals("projects"))button("Zpět",12,height-36,80,()->nav(tab.equals("picker")?"palette":"projects"));button("Zavřít",width-92,height-36,80,this::onClose);
        addRenderableWidget(Button.builder(Component.translatable("roadbuilder.update.title"), b -> minecraft.gui.setScreen(new UpdateScreen(this, ClientUpdateChecker.INSTANCE)))
            .bounds(width/2-60,height-36,120,20).build());
    }
    private void pick(String value){if(nameBox!=null)name=nameBox.getValue();send("pick","",value);onClose();}
    private static String roleName(String role){return switch(role){case "asphalt"->"Asfalt";case "curb"->"Obrubníky";case "sidewalk"->"Chodník";case "white"->"Bílé čáry";case "yellow"->"Žluté čáry";case "shoulder"->"Krajnice";case "drain"->"Vpusti";case "crosswalk"->"Přechod";case "stop"->"Stopčára";case "arrow"->"Šipky";case "island"->"Ostrůvky";case "median"->"Dělicí pás";case "foundation"->"Podloží";default->role;};}
    private void step(String label,String op,String key,int value,int x,int y,int w){button(label+": "+value,x,y,w-70,()->{});button("−",x+w-66,y,30,()->send(op,key,Integer.toString(key.equals("end_width")&&value==3?0:value-1)));button("+",x+w-32,y,32,()->send(op,key,Integer.toString(key.equals("end_width")&&value==0?3:value+1)));}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xee101c29);g.fill(0,0,width,26,0xff183c4b);g.text(font,"DEJVAX  /  ROAD BUILDING STUDIO",12,9,0xff73e0d1);
        super.extractRenderState(g,mx,my,delta);
        int y=tab.equals("progress")?86:tab.equals("route")?88:148;
        for(String line:lines){g.text(font,font.plainSubstrByWidth(line,width-24),12,y,0xffc7dce5);y+=11;}
        if(tab.equals("picker")){int columns=Math.max(4,(width-24)/36);for(int i=0;i<icons.size();i++)g.item(new ItemStack(icons.get(i).asItem()),20+i%columns*36,89+i/columns*24);}
        if(state!=null&&!state.message().isEmpty())g.text(font,font.plainSubstrByWidth(state.message(),width-24),12,height-12,0xffffca71);
    }
    @Override public boolean isPauseScreen(){return false;}
}
