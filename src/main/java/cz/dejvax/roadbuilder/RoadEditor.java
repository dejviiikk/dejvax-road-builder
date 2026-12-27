package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.road.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/** Geometry only. Studio never places, breaks, clears or fills world blocks. */
public final class RoadEditor {
    public static final class Session {
        public final List<RoadPlanner.Point> points=new ArrayList<>();
        public RoadSettings settings=RoadSettings.preset("city");
        public RoadOptions options=RoadOptions.defaults();
        public final List<RoadPlanner.Route> staged=new ArrayList<>();
        public final List<BlockPos> attachments=new ArrayList<>();
        public ResourceKey<Level> dimension;
        public void invalidate(){}
    }
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    public static Session session(ServerPlayer player){return SESSIONS.computeIfAbsent(player.getUUID(),id->new Session());}
    public static void message(ServerPlayer player,String text){player.sendSystemMessage(Component.literal("[Dejvax] "+text));}
    public static void requirePlanner(ServerPlayer player){if(player.isSpectator())throw new IllegalArgumentException("Editor není dostupný divákům.");}
    public static void addPoint(ServerPlayer player,BlockPos pos){
        requirePlanner(player);Session s=session(player);
        if((!s.points.isEmpty()||!s.staged.isEmpty()||!s.attachments.isEmpty())&&!player.level().dimension().equals(s.dimension))throw new IllegalArgumentException("Nejprve vymaž rozpracovanou trasu.");
        if(s.points.size()>=16)throw new IllegalArgumentException("Nejvýše 16 bodů na trasu.");
        var point=new RoadPlanner.Point(pos.getX(),pos.getY(),pos.getZ());
        if(!s.points.isEmpty()&&s.points.getLast().equals(point))throw new IllegalArgumentException("Vyber jiný bod.");
        s.dimension=player.level().dimension();s.points.add(point);
    }
    public static void stage(ServerPlayer player){
        requirePlanner(player);Session s=session(player);
        if(s.staged.size()+s.attachments.size()>=7)throw new IllegalArgumentException("Síť smí obsahovat nejvýše 8 tras.");
        RoadPlanner.plan(s.points,s.settings,s.options);s.staged.add(new RoadPlanner.Route(s.points,s.settings,s.options));s.points.clear();
    }
    public static void attach(ServerPlayer player,BlockPos pos){
        requirePlanner(player);Session s=session(player);
        if((!s.points.isEmpty()||!s.staged.isEmpty()||!s.attachments.isEmpty())&&!player.level().dimension().equals(s.dimension))throw new IllegalArgumentException("Nejprve vymaž trasu.");
        if(s.staged.size()+s.attachments.size()>=7)throw new IllegalArgumentException("Příliš mnoho tras.");
        RoadConnections.inspect(player,pos,s.options);
        if(s.attachments.contains(pos))throw new IllegalArgumentException("Tato cesta je už připojena.");
        s.dimension=player.level().dimension();s.attachments.add(pos.immutable());
    }
    public static List<RoadPlanner.Route> routes(ServerPlayer player,Map<BlockPos,BlockState> observed){
        Session s=session(player);
        if(!player.level().dimension().equals(s.dimension))throw new IllegalArgumentException("Vyber body v této dimenzi.");
        List<RoadPlanner.Route> routes=new ArrayList<>(s.staged);
        for(BlockPos pos:s.attachments){var connection=RoadConnections.inspect(player,pos,s.options);routes.add(connection.route());observed.putAll(connection.observed());}
        if(!s.points.isEmpty())routes.add(new RoadPlanner.Route(s.points,s.settings,s.options));
        return List.copyOf(routes);
    }
    public static List<RoadPlanner.Cell> planNetwork(ServerPlayer player,Map<BlockPos,BlockState> observed){return AdvancedRoadPlanner.network(routes(player,observed));}
    public static void clear(ServerPlayer player){var s=session(player);s.points.clear();s.staged.clear();s.attachments.clear();s.dimension=player.level().dimension();}
    public static void disconnected(UUID id){SESSIONS.remove(id);}
    public static void reset(){SESSIONS.clear();}
    private RoadEditor(){}
}
