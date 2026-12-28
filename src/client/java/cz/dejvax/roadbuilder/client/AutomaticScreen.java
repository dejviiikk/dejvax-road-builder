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
    private boolean history;private int page;private String confirmation="";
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
            button("confirm",x,y,w,()->{String op=confirmation;confirmation="";send(op);});
            button("back",x,y+24,w,()->{confirmation="";rebuildWidgets();});
        }else if(history){
            int count=Math.max(1,(height-112)/24),start=page*count;
            for(int i=start;i<Math.min(start+count,state.history().size());i++){
                var row=state.history().get(i);String op=row.status().equals("UNDONE")?"redo":"undo";boolean enabled=Set.of("BUILT","UNDONE","CONFLICT").contains(row.status());
                addRenderableWidget(Button.builder(Component.literal("#"+(i+1)+" ").append(text("status."+row.status())).append(" ").append(text(op)),b->action(op,state.size(),row.id().toString())).bounds(x,y+(i-start)*24,w,20).build()).active=enabled;
            }
            button("previous",x,height-66,28,()->{page=Math.max(0,page-1);rebuildWidgets();});button("next",x+32,height-66,28,()->{if((page+1)*count<state.history().size())page++;rebuildWidgets();});
            button("back",x+64,height-66,w-64,()->{history=false;rebuildWidgets();});
        }else {
            int bw=(w-8)/3;for(int i=0;i<3;i++){int size=128<<i;addRenderableWidget(Button.builder(Component.literal((state.size()==size?"> ":"")+size),b->action("size",size,"")).bounds(x+i*(bw+4),y,bw,20).build());}
            if(state.phase().equals("preview")){
                button("build",x,y+24,w,()->{confirmation="build";rebuildWidgets();});
                button("manual",x,y+48,w,()->{send("manual");onClose();});
                button("regenerate",x,y+72,w,()->send("regenerate"));
                button("cancel",x,y+96,w,()->send("cancel"));
            }else {
                button("scan",x,y+24,w,()->send("scan"));button("history",x,y+48,w,()->{history=true;send("history");rebuildWidgets();});
                button("load",x,y+72,w,()->{confirmation="load";rebuildWidgets();});button("cancel",x,y+96,w,()->send("cancel"));
            }
        }
        button("close",width-92,height-28,80,this::onClose);
    }
    private static final int[] COLORS={0xff515966,0xff376e49,0xff737b89,0xff286aaa,0xffa3544d,0xffb98a46,0xffffda62};
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float delta){
        g.fill(0,0,width,height,0xf0101c29);g.text(font,text("title"),12,12,0xff73e0d1);
        if(state!=null){
            int size=Math.min(width/2-24,height-106),x=12,y=38;
            for(int dz=0;dz<64;dz++)for(int dx=0;dx<64;dx++){int k=state.map()[dz*64+dx];g.fill(x+dx*size/64,y+dz*size/64,x+(dx+1)*size/64,y+(dz+1)*size/64,COLORS[k]);}
            g.text(font,state.size()+" x "+state.size()+"   X "+state.x()+" / Z "+state.z(),x,y+size+5,0xffd0dce5);
            g.text(font,text("legend"),12,height-55,0xffdfdfdf);
            String message=text(state.message()).getString();
            if(!confirmation.isEmpty())message=text(confirmation.equals("load")?"load_warning":"build_warning").getString();
            var lines=font.split(Component.literal(message),width-24);int ly=height-42;
            for(int i=0;i<Math.min(2,lines.size());i++)g.text(font,lines.get(i),12,ly+i*10,0xffffca71);
            if(!history)g.text(font,text("summary",state.progress(),state.total(),state.blocks(),state.connections()),12,26,0xffd0dce5);
            // Counts explain skipped areas even if no safe network can be generated.
            int cy=height-16;g.text(font,text("skipped",state.counts()[0],state.counts()[3],state.counts()[4]+state.counts()[5]),12,cy,0xffb8c5cd);
        }
        super.extractRenderState(g,mx,my,delta);
    }
    @Override public boolean isPauseScreen(){return false;}
}
