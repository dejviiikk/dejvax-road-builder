package cz.dejvax.roadbuilder.automatic;

import cz.dejvax.roadbuilder.RoadBlocks;
import cz.dejvax.roadbuilder.manual.Blueprint;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.*;

public final class AutomaticPackets {
    public record History(UUID id,String status,int blocks,String dimension){}
    public record State(int size,int x,int z,String phase,String message,int progress,int total,int blocks,int connections,int[] counts,byte[] map,List<History> history,String material){}
    public record Action(String op,int size,String id) implements CustomPacketPayload {
        public static final Type<Action> TYPE=new Type<>(RoadBlocks.id("automatic_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=StreamCodec.of((b,p)->{b.writeUtf(p.op,24);b.writeInt(p.size);b.writeUtf(p.id,40);},b->new Action(b.readUtf(24),b.readInt(),b.readUtf(40)));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record View(String json,boolean open) implements CustomPacketPayload {
        public static final Type<View> TYPE=new Type<>(RoadBlocks.id("automatic_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.of((b,p)->{b.writeUtf(p.json,100000);b.writeBoolean(p.open);},b->new View(b.readUtf(100000),b.readBoolean()));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Ghost(String dimension,List<Blueprint.Entry> entries){}
    public record Preview(String json,boolean first,boolean last) implements CustomPacketPayload {
        public static final Type<Preview> TYPE=new Type<>(RoadBlocks.id("automatic_preview"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Preview> CODEC=StreamCodec.of((b,p)->{b.writeUtf(p.json,180000);b.writeBoolean(p.first);b.writeBoolean(p.last);},b->new Preview(b.readUtf(180000),b.readBoolean(),b.readBoolean()));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(){
        PayloadTypeRegistry.serverboundPlay().register(Action.TYPE,Action.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(View.TYPE,View.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Preview.TYPE,Preview.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Action.TYPE,(p,c)->AutomaticService.handle(c.player(),p));
    }
    private AutomaticPackets(){}
}
