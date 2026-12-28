package cz.dejvax.roadbuilder.client;

import cz.dejvax.roadbuilder.automatic.*;
import cz.dejvax.roadbuilder.manual.*;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class AutomaticScreen extends Screen {
    public static AutomaticPackets.State state;
    private static final List<Blueprint.Entry> incoming=new ArrayList<>();
    private static String incomingDimension="";
    private static boolean receiving;
    private boolean history,settings;private int page;private String confirmation="",confirmationId="";
    public AutomaticScreen(){super(text("title"));}
    private static Component text(String key,Object...args){return Component.translatable("roadbuilder.auto."+key,args);}
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(AutomaticPackets.View.TYPE,(packet,context)->{
            state=BlueprintPackets.JSON.fromJson(packet.json(),AutomaticPackets.State.class);
            var mc=Minecraft.getInstance();if(mc.gui.screen() instanceof AutomaticScreen s)s.rebuildWidgets();else if(packet.open())mc.gui.setScreen(new AutomaticScreen());
        });
        ClientPlayNetworking.registerGlobalReceiver(AutomaticPackets.Preview.TYPE,(packet,context)->{
            var ghost=BlueprintPackets.JSON.fromJson(packet.json(),AutomaticPackets.Ghost.class);
            if(packet.first()){incoming.clear();incomingDimension=ghost.dimension();receiving=true;RoadBuilderClient.automaticPreview(incomingDimension,List.of());}
            if(!receiving||!incomingDimension.equals(ghost.dimension()))return;
            if(incoming.size()+ghost.entries().size()>40000){reset();return;}
            incoming.addAll(ghost.entries());
            if(packet.last()){RoadBuilderClient.automaticPreview(incomingDimension,List.copyOf(incoming));incoming.clear();receiving=false;}
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->reset());
    }
    public static void reset(){state=null;incoming.clear();receiving=false;RoadBuilderClient.automaticPreview("minecraft:overworld",List.of());}
    public static void action(String op,int size,String id){ClientPlayNetworking.send(new AutomaticPackets.Action(op,size,id));}
    private void send(String op){action(op,state==null?512:state.size(),"");}
    private void button(String key,int x,int y,int w,Runnable run){addRenderableWidget(Button.builder(text(key),b->run.run()).bounds(x,y,w,20).build());}
    @Override protected void init(){
        if(state==null)return;int x=width/2+8,w=width-x-12,y=38;
        if(!confirmation.isEmpty()){
            button("confirm",x,y,w,()->{String op=confirmation,id=confirmationId;confirmation="";confirmationId="";action(op,state.size(),id);});
            button("back",x,y+24,w,()->{confirmation="";confirmationId="";rebuildWidgets();});
        }else if(history){
            int count=Math.max(1,(height-112)/24),start=page*count;
            for(int i=start;i<Math.min(start+count,state.history().size());i++){
                var row=state.history().get(i);String op=row.status().equals("UNDONE")?"redo":"undo";boolean enabled=Set.of("BUILT","UNDONE","CONFLICT").contains(row.status());
                addRenderableWidget(Button.builder(Component.literal("#"+(i+1)+" ").append(text("status."+row.status())).append(" ").append(text(op)),b->{confirmation=op;confirmationId=row.id().toString();rebuildWidgets();}).bounds(x,y+(i-start)*24,w,20).build()).active=enabled;
            }
            button("previous",x,height-66,28,()->{page=Math.max(0,page-1);rebuildWidgets();});button("next",x+32,height-66,28,()->{if((page+1)*count<state.history().size())page++;rebuildWidgets();});
            button("back",x+64,height-66,w-64,()->{history=false;rebuildWidgets();});
        }else if(settings){
            int bw=(w-8)/3;for(int i=0;i<3;i++){int size=128<<i;addRenderableWidget(Button.builder(Component.literal((state.size()==size?"> ":"")+size),b->action("size",size,"")).bounds(x+i*(bw+4),y,bw,20).build());}
            button("material."+state.material(),x,y+24,w,()->{var values=cz.dejvax.roadbuilder.road.RoadSettings.Material.values();var current=cz.dejvax.roadbuilder.road.RoadSettings.Material.valueOf(state.material());action("material",state.size(),values[(current.ordinal()+1)%values.length].name());});
            button("history",x,y+48,w,()->{history=true;send("history");rebuildWidgets();});
            button("load",x,y+72,w,()->{confirmation="load";rebuildWidgets();});
            button("back",x,y+96,w,()->{settings=false;rebuildWidgets();});
        }else {
            if(state.phase().equals("preview")){
                button("build",x,y,w,()->{confirmation="build";rebuildWidgets();});
                button("manual",x,y+24,w,()->{send("manual");onClose();});
                button("regenerate",x,y+48,w,()->send("regenerate"));
            }else if(Set.of("scanning","planning","preparing","loading","building").contains(state.phase())){
                button("cancel",x,y,w,()->send("cancel"));
            }else {
                button("scan",x,y,w,()->send("scan"));
            }
            button("settings",x,height-54,w,()->{settings=true;rebuildWidgets();});
        }
        if(settings||history||state.phase().equals("preview"))button("cancel",12,height-28,Math.max(100,width/2-24),()->send("cancel"));
        button("close",width-92,height-28,80,this::onClose);
    }
    private static final int[] COLORS={0xff515966,0xff376e49,0xffaebdcc,0xff286aaa,0xffa3544d,0xffb98a46,0xffffda62,0xffbd83d4};
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xf0101c29);g.text(font,text("title"),12,12,0xff73e0d1);
        if(state!=null){
            int size=Math.min(width/2-24,height-130),x=12,y=38;
            for(int dz=0;dz<64;dz++)for(int dx=0;dx<64;dx++){int k=state.map()[dz*64+dx];g.fill(x+dx*size/64,y+dz*size/64,x+(dx+1)*size/64,y+(dz+1)*size/64,COLORS[k]);}
            g.text(font,state.size()+" x "+state.size()+"   X "+state.x()+" / Z "+state.z(),x,y+size+5,0xffd0dce5);
            var legend=font.split(text("legend"),width/2-24);for(int i=0;i<Math.min(4,legend.size());i++)g.text(font,legend.get(i),12,y+size+17+i*10,0xffdfdfdf);
            String message=text(state.message()).getString();
            if(!confirmation.isEmpty())message=text(confirmation.equals("load")?"load_warning":confirmation.equals("undo")||confirmation.equals("redo")?"history_warning":"build_warning").getString();
            int rx=width/2+8,rw=width-rx-12;
            int ly=!confirmation.isEmpty()?92:settings?height-60:history?height-45:state.phase().equals("preview")?112:70;
            var lines=font.split(Component.literal(message),rw);
            int messageLimit=settings||history?height-32:height-62;
            for(int i=0;i<Math.min(4,lines.size())&&ly+i*10<messageLimit;i++)g.text(font,lines.get(i),rx,ly+i*10,0xffffca71);
            if(!history)g.text(font,text("summary",state.progress(),state.total(),state.blocks(),state.connections()),12,26,0xffd0dce5);
            if(!settings&&!history&&confirmation.isEmpty()){
                int cy=ly+Math.min(4,lines.size())*10+8;
                int[] kinds={5,3,4,0,7};String[] reasons={"slope","water","building","chunks","uncertain"};
                for(int i=0;i<kinds.length;i++)if(state.counts()[kinds[i]]>0){
                    var explanation=font.split(text((state.phase().equals("preview")?"count.":"reason.")+reasons[i],state.counts()[kinds[i]]),rw);
                    for(var line:explanation){if(cy<height-64)g.text(font,line,rx,cy,0xffb8c5cd);cy+=10;}
                }
            }
        }
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public boolean isPauseScreen(){return false;}
}
