package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.road.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/** Explicit bounded import of a straight road; never guesses at an unknown material or a curved junction. */
public final class RoadConnections {
    public record Connection(RoadPlanner.Route route, BlockPos center, Map<BlockPos, BlockState> observed) {}
    public static Connection inspect(ServerPlayer player, BlockPos selected, RoadOptions requested) {
        var level = player.level();
        Map<BlockPos, BlockState> observed = new LinkedHashMap<>();
        java.util.function.Function<BlockPos, BlockState> read = pos -> {
            if (!level.hasChunkAt(pos)) throw new IllegalArgumentException("Napojení zasahuje nenačtený chunk.");
            BlockState state = level.getBlockState(pos); observed.put(pos.immutable(), state); return state;
        };
        if (!RoadBlocks.carriageway(read.apply(selected))) throw new IllegalArgumentException("Napojení vyžaduje asfaltový povrch tohoto modu; vyber jeho střed.");
        int xRun = run(selected, 1, 0, read) + run(selected, -1, 0, read);
        int zRun = run(selected, 0, 1, read) + run(selected, 0, -1, read);
        if (Math.abs(xRun-zRun) < 5) throw new IllegalArgumentException("Směr cesty není jednoznačný. Vyber rovný úsek mimo křižovatku.");
        boolean alongX = xRun > zRun; int dx = alongX ? 1 : 0, dz = alongX ? 0 : 1;
        int left = run(selected, -dz, dx, read), right = run(selected, dz, -dx, read);
        int width = left+right+1;
        if (width < 3 || width > 21) throw new IllegalArgumentException("Rozpoznaná vozovka musí být široká 3–21 bloků.");
        // The generator offsets even widths to the left of the selected center.
        int shift = Math.floorDiv(left-right,2);
        BlockPos center = selected.offset(-dz*shift, 0, dx*shift);
        int sidewalk = 0;
        BlockPos side = selected.offset(-dz*(left+1), 0, dx*(left+1));
        if (read.apply(side).is(RoadBlocks.BLOCKS.get("curb"))) {
            while(sidewalk<6 && read.apply(side.offset(-dz*(sidewalk+1),0,dx*(sidewalk+1))).is(RoadBlocks.BLOCKS.get("sidewalk_tiles")))sidewalk++;
        }
        int other = 0; side=selected.offset(dz*(right+1),0,-dx*(right+1));
        if(read.apply(side).is(RoadBlocks.BLOCKS.get("curb"))) {
            while(other<6 && read.apply(side.offset(dz*(other+1),0,-dx*(other+1))).is(RoadBlocks.BLOCKS.get("sidewalk_tiles")))other++;
        }
        if(other!=sidewalk)throw new IllegalArgumentException("Napojení očekává stejné chodníky na obou stranách.");
        int span = (int)Math.ceil(Math.max(width, requested.endWidth())/2.0) + (requested.turnLanes()?2:0) + 18;
        // Check full cross-sections and bordering curbs: refuse a guessed bend or width change.
        for(int s=-span;s<=span;s++) for(int lateral=-right;lateral<=left;lateral++) {
            BlockPos pos=selected.offset(dx*s-dz*lateral,0,dz*s+dx*lateral);
            if(!RoadBlocks.carriageway(read.apply(pos)))throw new IllegalArgumentException("Pro napojení je potřeba alespoň "+span+" bloků rovné cesty na každou stranu vybraného bodu.");
        }
        int lanes=1;
        for(int s=-span;s<=span;s++) {
            int dividers=0;
            for(int lateral=-right;lateral<=left;lateral++) {
                var name=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(read.apply(selected.offset(dx*s-dz*lateral,0,dz*s+dx*lateral)).getBlock()).getPath();
                if(name.startsWith("white_marking_") || name.startsWith("yellow_marking_"))dividers++;
                if(name.startsWith("crosswalk_") || name.startsWith("stop_line_") || name.startsWith("turn_arrow_"))throw new IllegalArgumentException("Vyber rovný úsek bez další křižovatky nebo přechodu v okolí.");
            }
            lanes=Math.max(lanes,dividers+1);
            for(int sign:new int[]{-1,1}) {
                int edge=sign<0?-right-1:left+1;
                BlockPos boundary=selected.offset(dx*s-dz*edge,0,dz*s+dx*edge);
                if(RoadBlocks.carriageway(read.apply(boundary)))throw new IllegalArgumentException("Stávající vozovka v místě napojení mění šířku nebo směr.");
                if(sidewalk>0) {
                    if(!read.apply(boundary).is(RoadBlocks.BLOCKS.get("curb")))throw new IllegalArgumentException("Obruba stávající cesty není souvislá.");
                    for(int step=1;step<=sidewalk;step++) {
                        if(!read.apply(boundary.offset(-dz*sign*step,0,dx*sign*step)).is(RoadBlocks.BLOCKS.get("sidewalk_tiles")))throw new IllegalArgumentException("Chodník stávající cesty mění šířku.");
                    }
                }
            }
        }
        RoadSettings.Material material = RoadSettings.Material.STANDARD; RoadSettings.Marking marking=RoadSettings.Marking.NONE;
        for(var state:observed.values()) {
            String name=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            if(name.endsWith("_dark"))material=RoadSettings.Material.DARK;
            if(name.endsWith("_light"))material=RoadSettings.Material.LIGHT;
            if(name.startsWith("white_marking"))marking=RoadSettings.Marking.WHITE;
            if(name.startsWith("yellow_marking"))marking=RoadSettings.Marking.YELLOW;
        }
        var settings = new RoadSettings(width,Math.min(4,lanes),sidewalk,material,marking);
        var options=RoadOptions.defaults().with("curve",0).with("foundation",0)
            .with("crossings", requested.crossings()?1:0).with("turn_lanes",requested.turnLanes()?1:0).with("islands",requested.islands()?1:0);
        BlockPos a=center.offset(-dx*span,0,-dz*span),b=center.offset(dx*span,0,dz*span);
        int phase=0;
        if(marking!=RoadSettings.Marking.NONE) {
            int best=-1;
            for(int candidate=0;candidate<6;candidate++) {
                int score=0;
                for(int s=0;s<12;s++) {
                    boolean painted=false;
                    for(int lateral=-right;lateral<=left;lateral++) {
                        var state=read.apply(a.offset(dx*s-dz*lateral,0,dz*s+dx*lateral));
                        var name=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                        painted|=name.startsWith("white_marking_") || name.startsWith("yellow_marking_");
                    }
                    if(painted==((s+candidate)%6<3))score++;
                }
                if(score>best){best=score;phase=candidate;}
            }
        }
        var route=new RoadPlanner.Route(List.of(point(a),point(b)),settings,options,true,phase);
        return new Connection(route,center,Map.copyOf(observed));
    }
    private static RoadPlanner.Point point(BlockPos p){return new RoadPlanner.Point(p.getX(),p.getY(),p.getZ());}
    private static int run(BlockPos start,int dx,int dz,java.util.function.Function<BlockPos,BlockState> read){
        int length=0;
        while(length<64 && RoadBlocks.carriageway(read.apply(start.offset(dx*(length+1),0,dz*(length+1)))))length++;
        return length;
    }
    private RoadConnections() {}
}
