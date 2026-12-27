package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.road.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.*;
import java.util.List;

public class RoadGameTests {
    @GameTest public void registeredBlocksAndDirectionalStates(GameTestHelper helper){
        helper.assertTrue(RoadBlocks.BLOCKS.size()==24,"All 24 blocks remain registered");
        for(var e:RoadBlocks.BLOCKS.entrySet())helper.assertTrue(BuiltInRegistries.BLOCK.getKey(e.getValue()).equals(RoadBlocks.id(e.getKey())),"Stable registry ids");
        helper.assertTrue(RoadBlocks.TOOL instanceof RoadDesignTool,"Existing tool upgraded in place");
        var cell=new RoadPlanner.Cell(new RoadPlanner.Point(0,0,0),RoadPlanner.Surface.YELLOW,true);
        helper.assertTrue(RoadBlocks.state(cell,RoadSettings.preset("city")).getValue(RotatedPillarBlock.AXIS)==Direction.Axis.X,"Directional marking");helper.succeed();
    }
    @GameTest public void planningNeverBuildsAndAutomaticCommandsAreAbsent(GameTestHelper helper){
        helper.setBlock(3,1,3,Blocks.DIAMOND_BLOCK);
        var points=List.of(new RoadPlanner.Point(0,1,3),new RoadPlanner.Point(6,1,3));
        var result=AdvancedRoadPlanner.network(List.of(new RoadPlanner.Route(points,RoadSettings.preset("city"),RoadOptions.defaults())));
        helper.assertTrue(!result.isEmpty(),"Planner creates a template");helper.assertBlockPresent(Blocks.DIAMOND_BLOCK,3,1,3);
        var root=helper.getLevel().getServer().getCommands().getDispatcher().getRoot().getChild("road");
        for(String name:List.of("build","preview","undo"))helper.assertTrue(root.getChild(name)==null,"Automatic command removed: "+name);
        helper.succeed();
    }
}
