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
    @GameTest public void registeredBlocksAndDirectionalStates(GameTestHelper helper) {
        helper.assertTrue(RoadBlocks.BLOCKS.size() == 13, "All 13 road blocks must be registered");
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

    @GameTest(maxTicks = 80) public void editorPreviewBuildProtectionAndUndo(GameTestHelper helper) {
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
                helper.succeed();
            });
        });
    }
    private static void expectRejected(GameTestHelper helper, Runnable action) {
        boolean rejected = false;
        try { action.run(); } catch (IllegalArgumentException ex) { rejected = true; }
        helper.assertTrue(rejected, "Unsafe or unconfirmed operation must be rejected");
    }
}
