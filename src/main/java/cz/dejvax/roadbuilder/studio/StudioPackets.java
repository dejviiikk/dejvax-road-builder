package cz.dejvax.roadbuilder.studio;

import cz.dejvax.roadbuilder.RoadBlocks;
import cz.dejvax.roadbuilder.manual.*;
import cz.dejvax.roadbuilder.road.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import java.util.*;

public final class StudioPackets {
    public record Row(UUID id,String name,boolean paused,boolean visible,int mask,int opacity,boolean legacy){}
    public record Material(String block,int total,int remaining){}
    public record State(List<Row> projects,UUID selected,UUID editing,String name,List<RoadPlanner.Point> points,RoadSettings settings,RoadOptions options,Map<String,String> palette,boolean legacy,String picking,String message,BlueprintProgress.Summary progress,List<Material> materials){}
    public record Action(String op,String id,String key,String value) implements CustomPacketPayload {
        public static final Type<Action> TYPE=new Type<>(RoadBlocks.id("studio_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=StreamCodec.of((b,p)->{b.writeUtf(p.op,32);b.writeUtf(p.id,40);b.writeUtf(p.key,64);b.writeUtf(p.value,512);},b->new Action(b.readUtf(32),b.readUtf(40),b.readUtf(64),b.readUtf(512)));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record View(String json,boolean open) implements CustomPacketPayload {
        public static final Type<View> TYPE=new Type<>(RoadBlocks.id("studio_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf,View> CODEC=StreamCodec.of((b,p)->{b.writeUtf(p.json,240000);b.writeBoolean(p.open);},b->new View(b.readUtf(240000),b.readBoolean()));
        public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(){PayloadTypeRegistry.serverboundPlay().register(Action.TYPE,Action.CODEC);PayloadTypeRegistry.clientboundPlay().register(View.TYPE,View.CODEC);ServerPlayNetworking.registerGlobalReceiver(Action.TYPE,(p,c)->StudioService.handle(c.player(),p));}
    private StudioPackets(){}
}
