package cz.dejvax.roadbuilder.manual;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import cz.dejvax.roadbuilder.RoadBlocks;
import java.util.*;

public final class BlueprintPackets {
    public static final Gson JSON=new Gson();
    public record Fragment(UUID id,UUID owner,String name,String dimension,int opacity,boolean visible,boolean selected,List<Blueprint.Entry> entries,int viewMask) {}
    public record Page(UUID transfer,int index,int total,String json) implements CustomPacketPayload {
        public static final Type<Page> TYPE=new Type<>(RoadBlocks.id("blueprint_page"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Page> CODEC=StreamCodec.of((buf,p)->{
            buf.writeUUID(p.transfer);buf.writeVarInt(p.index);buf.writeVarInt(p.total);buf.writeUtf(p.json,240_000);
        },buf->new Page(buf.readUUID(),buf.readVarInt(),buf.readVarInt(),buf.readUtf(240_000)));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Progress(UUID project,BlueprintProgress.Summary summary)implements CustomPacketPayload {
        public static final Type<Progress> TYPE=new Type<>(RoadBlocks.id("blueprint_progress"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Progress> CODEC=StreamCodec.of((b,p)->{
            b.writeUUID(p.project);var s=p.summary;
            b.writeVarInt(s.total());b.writeVarInt(s.complete());b.writeVarInt(s.missing());b.writeVarInt(s.wrong());b.writeVarInt(s.obstructed());b.writeVarInt(s.unloaded());b.writeVarInt(s.sections());b.writeVarInt(s.completeSections());
        },b->new Progress(b.readUUID(),new BlueprintProgress.Summary(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt())));
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public static void register(){PayloadTypeRegistry.clientboundPlay().register(Page.TYPE,Page.CODEC);PayloadTypeRegistry.clientboundPlay().register(Progress.TYPE,Progress.CODEC);}
    private BlueprintPackets(){}
}
