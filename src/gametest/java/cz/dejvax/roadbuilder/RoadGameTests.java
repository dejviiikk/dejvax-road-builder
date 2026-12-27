package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.road.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import java.util.Optional;

public class RoadGameTests {
    private static boolean automaticTestRunning;
    private static void runAutomaticTest(GameTestHelper helper,Runnable body){
        // The production auto builder intentionally admits one job globally. Own that queue
        // for the whole asynchronous scenario, independent of Fabric's randomized test order.
        helper.startSequence().thenWaitUntil(()->helper.assertTrue(!automaticTestRunning,"Waiting for automatic test queue"))
            .thenExecute(()->{automaticTestRunning=true;body.run();});
    }
    private static ServerPlayer builder(GameTestHelper helper,String name) {
        var server=helper.getLevel().getServer();
        var cookie=CommonListenerCookie.createInitial(new GameProfile(java.util.UUID.randomUUID(),name),false);
        var player=new ServerPlayer(server,helper.getLevel(),cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection,player,cookie);player.setGameMode(GameType.CREATIVE);
        server.getPlayerList().op(new NameAndId(player.getGameProfile()),Optional.of(LevelBasedPermissionSet.GAMEMASTER),Optional.of(true));
        return player;
    }
    @GameTest(structure="dejvax_road_builder_test:advanced",setupTicks=40,maxTicks=500)
    public void advancedJunctionHillConnectionAndSnapshot(GameTestHelper helper) {
        runAutomaticTest(helper,()->runAdvancedScenario(helper));
    }
    private static void runAdvancedScenario(GameTestHelper helper){
        var player=builder(helper,"advanced-builder");var level=helper.getLevel();
        for(int x=2;x<110;x++)for(int z=2;z<110;z++) {
            helper.setBlock(x,1,z,Blocks.STONE);helper.setBlock(x,2,z,Blocks.STONE);
        }
        var s=RoadEditor.session(player);s.settings=RoadSettings.preset("city");
        s.options=RoadOptions.defaults().mode(RoadOptions.Mode.X).with("turn_lanes",1).with("islands",1);
        RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(56,2,56)));
        RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(96,2,56)));
        RoadEditor.preview(player);
        helper.assertBlockPresent(Blocks.STONE,56,2,56);
        // Even a changed no-op headroom block invalidates the accepted preview.
        helper.setBlock(56,3,56,Blocks.STONE);
        expectRejected(helper,()->RoadEditor.build(player));
        helper.setBlock(56,3,56,Blocks.AIR);
        RoadEditor.preview(player);RoadEditor.build(player);
        helper.runAfterDelay(20,()->{
            helper.assertBlockPresent(RoadBlocks.BLOCKS.get("asphalt_dark"),56,2,56);
            helper.assertBlockPresent(RoadBlocks.BLOCKS.get("asphalt_dark"),56,2,61); // No old transverse curb.
            helper.assertTrue(s.preview.isEmpty(),"Building consumes the preview");
            helper.assertTrue(s.undo!=null,"Completed junction has undo history");
            long crossings=s.undo.changes().stream().filter(c->c.after().is(RoadBlocks.BLOCKS.get("crosswalk_dark"))).count();
            long islands=s.undo.changes().stream().filter(c->c.after().is(RoadBlocks.BLOCKS.get("traffic_island")) && c.pos().getY()==helper.absolutePos(new BlockPos(0,3,0)).getY()).count();
            helper.assertTrue(crossings>0 && islands>0,"Crosswalks and raised traffic islands must be built");
            RoadEditor.undo(player);
            helper.runAfterDelay(20,()->{
                helper.assertBlockPresent(Blocks.STONE,56,2,56);
                helper.assertBlockPresent(Blocks.AIR,56,3,65);
                s.points.clear();s.options=RoadOptions.defaults().with("slope",10);
                RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(36,2,40)));
                RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(76,2,40)));
                helper.setBlock(50,4,40,Blocks.STONE);
                expectRejected(helper,()->RoadEditor.preview(player));
                s.options=s.options.with("earthworks",1);
                RoadEditor.preview(player);RoadEditor.build(player);
                helper.runAfterDelay(12,()->{
                    helper.assertBlockPresent(RoadBlocks.BLOCKS.get("asphalt_dark"),76,6,40);
                    helper.assertBlockPresent(Blocks.STONE,76,5,40);
                    helper.assertBlockPresent(Blocks.AIR,50,4,40);
                    RoadEditor.undo(player);
                    helper.runAfterDelay(12,()->{
                        helper.assertBlockPresent(Blocks.AIR,76,5,40);
                        helper.assertBlockPresent(Blocks.STONE,50,4,40);
                        helper.setBlock(50,4,40,Blocks.AIR);
                        testExistingRoadConnection(helper,player);
                    });
                });
            });
        });
    }
    private static void testExistingRoadConnection(GameTestHelper helper,ServerPlayer player) {
        var level=helper.getLevel();var s=RoadEditor.session(player);s.points.clear();s.options=RoadOptions.defaults();
        var start=helper.absolutePos(new BlockPos(10,2,56));var end=helper.absolutePos(new BlockPos(102,2,56));
        var settings=RoadSettings.preset("city");
        var cells=RoadPlanner.plan(java.util.List.of(new RoadPlanner.Point(start.getX(),start.getY(),start.getZ()),new RoadPlanner.Point(end.getX(),end.getY(),end.getZ())),settings,RoadOptions.defaults().with("curve",0));
        for(var c:cells)level.setBlock(new BlockPos(c.point().x(),c.point().y(),c.point().z()),RoadBlocks.state(c,settings),3);
        var selected=helper.absolutePos(new BlockPos(56,2,56));
        var inspected=RoadConnections.inspect(player,selected,s.options);
        helper.assertTrue(inspected.route().settings().width()==9 && inspected.route().settings().sidewalk()==3,"Existing cross-section must be detected");
        RoadEditor.attach(player,selected);
        RoadEditor.addPoint(player,selected);
        RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(56,2,94)));
        RoadEditor.preview(player);RoadEditor.build(player);
        helper.runAfterDelay(18,()->{
            helper.assertBlockPresent(RoadBlocks.BLOCKS.get("asphalt_dark"),56,2,61);
            helper.assertBlockPresent(RoadBlocks.BLOCKS.get("asphalt_dark"),56,2,56);
            helper.assertBlockPresent(RoadBlocks.BLOCKS.get("curb"),90,2,61);
            helper.assertTrue(s.undo!=null,"Connected road must be reversible");
            RoadEditor.undo(player);
            helper.runAfterDelay(18,()->{
                helper.assertBlockPresent(RoadBlocks.BLOCKS.get("curb"),56,2,61);
                s.points.clear();s.attachments.clear();s.options=RoadOptions.defaults().mode(RoadOptions.Mode.ROUNDABOUT);
                RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(56,2,56)));
                RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(98,2,56)));
                RoadEditor.preview(player);RoadEditor.build(player);
                helper.runAfterDelay(20,()->{
                    helper.assertBlockPresent(RoadBlocks.BLOCKS.get("traffic_island"),56,3,56);
                    helper.assertTrue(RoadBlocks.carriageway(helper.getBlockState(new BlockPos(70,2,56))),"Roundabout ring must be paved");
                    helper.assertTrue(RoadBlocks.carriageway(helper.getBlockState(new BlockPos(56,2,70))),"Ring must be continuous around the island");
                    RoadEditor.undo(player);
                    helper.runAfterDelay(20,()->{
                        helper.assertBlockPresent(Blocks.AIR,56,3,56);
                        helper.getLevel().getServer().getPlayerList().deop(new NameAndId(player.getGameProfile()));
                        automaticTestRunning=false;helper.succeed();
                    });
                });
            });
        });
    }
    @GameTest public void registeredBlocksAndDirectionalStates(GameTestHelper helper) {
        helper.assertTrue(RoadBlocks.BLOCKS.size() == 24, "All 24 road blocks must be registered");
        int i = 0;
        for (var entry : RoadBlocks.BLOCKS.entrySet()) {
            helper.assertTrue(BuiltInRegistries.BLOCK.getKey(entry.getValue()).equals(RoadBlocks.id(entry.getKey())), "Registry id must match assets");
            helper.assertTrue(entry.getValue().asItem() != net.minecraft.world.item.Items.AIR, "Every block needs an item");
            var pos = new BlockPos(i % 7, 1, i / 7);
            helper.setBlock(pos, entry.getValue());
            helper.assertBlockPresent(entry.getValue(), pos);
            i++;
        }
        var cell = new RoadPlanner.Cell(new RoadPlanner.Point(0, 0, 0), RoadPlanner.Surface.YELLOW, true);
        var state = RoadBlocks.state(cell, RoadSettings.preset("city"));
        helper.assertTrue(state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "X road marking must rotate to X");
        helper.succeed();
    }

    @GameTest(maxTicks = 500) public void editorPreviewBuildProtectionAndUndo(GameTestHelper helper) {
        runAutomaticTest(helper,()->runOriginalScenario(helper));
    }
    private static void runOriginalScenario(GameTestHelper helper){
        var server = helper.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(java.util.UUID.randomUUID(), "road-test-player"), false);
        var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.CREATIVE);
        server.getPlayerList().op(new NameAndId(player.getGameProfile()), Optional.of(LevelBasedPermissionSet.GAMEMASTER), Optional.of(true));
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) {
            helper.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 4; y++) helper.setBlock(x, y, z, Blocks.AIR);
        }
        var session = RoadEditor.session(player);
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "road width 7");
        helper.assertTrue(session.settings.width() == 7, "Width command must update editor settings");
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "road lanes 3");
        helper.assertTrue(session.settings.lanes() == 3, "Lane command must update editor settings");
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "road preset village");
        helper.assertTrue(session.settings.equals(RoadSettings.preset("village")), "Preset command must restore all parameters");
        player.setGameMode(GameType.SURVIVAL);
        expectRejected(helper, () -> RoadEditor.requireBuilder(player));
        player.setGameMode(GameType.CREATIVE);
        RoadEditor.addPoint(player, helper.absolutePos(new BlockPos(1, 1, 3)));
        RoadEditor.addPoint(player, helper.absolutePos(new BlockPos(6, 1, 3)));
        expectRejected(helper, () -> RoadEditor.build(player));
        helper.setBlock(3, 1, 3, Blocks.CHEST);
        expectRejected(helper, () -> RoadEditor.preview(player));
        helper.setBlock(3, 1, 3, Blocks.WATER);
        expectRejected(helper, () -> RoadEditor.preview(player));
        helper.setBlock(3, 1, 3, Blocks.STONE);
        helper.setBlock(3, 2, 3, Blocks.STONE);
        expectRejected(helper, () -> RoadEditor.preview(player));
        helper.setBlock(3, 2, 3, Blocks.AIR);
        RoadEditor.preview(player);
        helper.assertBlockPresent(Blocks.STONE, 3, 1, 3);
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "road material dark");
        expectRejected(helper, () -> RoadEditor.build(player));
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "road material standard");
        RoadEditor.preview(player);
        RoadEditor.build(player);
        helper.runAfterDelay(3, () -> {
            helper.assertBlockPresent(RoadBlocks.BLOCKS.get("asphalt_standard"), 3, 1, 4);
            // A later edit must survive Undo.
            helper.setBlock(3, 1, 4, Blocks.DIAMOND_BLOCK);
            RoadEditor.undo(player);
            helper.runAfterDelay(3, () -> {
                helper.assertBlockPresent(Blocks.STONE, 2, 1, 4);
                helper.assertBlockPresent(Blocks.DIAMOND_BLOCK, 3, 1, 4);
                server.getPlayerList().deop(new NameAndId(player.getGameProfile()));
                automaticTestRunning=false;helper.succeed();
            });
        });
    }
    private static void expectRejected(GameTestHelper helper, Runnable action) {
        boolean rejected = false;
        try { action.run(); } catch (IllegalArgumentException ex) { rejected = true; }
        helper.assertTrue(rejected, "Unsafe or unconfirmed operation must be rejected");
    }
}
