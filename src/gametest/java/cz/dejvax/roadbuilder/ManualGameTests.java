package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.manual.*;
import cz.dejvax.roadbuilder.road.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.*;

public class ManualGameTests {
    @GameTest public void manualSurvivalProjectPersistenceMaterialsAndExactStates(GameTestHelper helper)throws Exception {
        var server=helper.getLevel().getServer();
        var cookie=CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(),"manual-builder"),false);
        var player=new ServerPlayer(server,helper.getLevel(),cookie.gameProfile(),cookie.clientInformation());
        var connection=new Connection(PacketFlow.SERVERBOUND);new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection,player,cookie);player.setGameMode(GameType.SURVIVAL);
        for(int x=0;x<8;x++)for(int z=0;z<8;z++) {
            helper.setBlock(x,1,z,Blocks.DIRT);
            for(int y=2;y<7;y++)helper.setBlock(x,y,z,Blocks.AIR);
        }
        var session=RoadEditor.session(player);session.settings=new RoadSettings(3,1,0,RoadSettings.Material.STANDARD,RoadSettings.Marking.NONE);
        session.options=RoadOptions.defaults().with("foundation",0);
        RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(1,1,3)));
        RoadEditor.addPoint(player,helper.absolutePos(new BlockPos(6,1,3)));
        ManualConstruction.palette(player,"asphalt",Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.GRAY).defaultBlockState());
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack(),"road project create Ruční silnice");
        var first=ManualConstruction.selected(player);
        helper.assertBlockPresent(Blocks.DIRT,3,1,3);
        helper.assertTrue(first.materials().getOrDefault("minecraft:gray_concrete",0)>0,"Vanilla palette must appear in exact materials");
        var entry=first.entries().stream().filter(e->e.state().startsWith("minecraft:gray_concrete")).findFirst().orElseThrow();
        var pos=ManualConstruction.pos(entry);var materials=ManualConstruction.materials(first);
        helper.assertTrue(ManualConstruction.status(helper.getLevel(),entry,materials)==BlueprintProgress.Status.OBSTRUCTED,"Original terrain must be marked for removal");
        helper.getLevel().setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        helper.assertTrue(ManualConstruction.status(helper.getLevel(),entry,materials)==BlueprintProgress.Status.MISSING,"Excavated spot must be missing");
        helper.getLevel().setBlock(pos,Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLUE).defaultBlockState(),3);
        helper.assertTrue(ManualConstruction.status(helper.getLevel(),entry,materials)==BlueprintProgress.Status.WRONG,"New wrong vanilla material must be flagged");
        helper.getLevel().setBlock(pos,Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.GRAY).defaultBlockState(),3);
        helper.assertTrue(ManualConstruction.status(helper.getLevel(),entry,materials)==BlueprintProgress.Status.COMPLETE,"Exact expected block must complete requirement");
        var before=ManualConstruction.summary(player,first);
        ManualConstruction.display(player,65,null);ManualConstruction.create(player,"Druhý projekt");ManualConstruction.select(player,"Ruční silnice");
        var saved=new BlueprintStore(server.getWorldPath(LevelResource.ROOT).resolve("dejvax-road-builder/projects.json"));
        helper.assertTrue(saved.owned(player.getUUID()).size()==2,"Both projects must survive disk reload");
        helper.assertTrue(saved.selected(player.getUUID()).opacity()==65,"Opacity and selection must be persistent");
        helper.assertTrue(ManualConstruction.summary(player,saved.selected(player.getUUID())).complete()==before.complete(),"Progress must be recomputed from blocks after reload");
        var clear=first.entries().stream().filter(Blueprint.Entry::clear).findFirst().orElseThrow();
        helper.getLevel().setBlock(ManualConstruction.pos(clear),Blocks.STONE.defaultBlockState(),3);
        helper.assertTrue(ManualConstruction.status(helper.getLevel(),clear,materials)==BlueprintProgress.Status.OBSTRUCTED,"Clearance block must be highlighted as obstacle");
        helper.getLevel().setBlock(ManualConstruction.pos(clear),Blocks.AIR.defaultBlockState(),3);
        ManualConstruction.delete(player,"Druhý projekt");
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.GRAY)),"Deleting a template must not remove built blocks");
        helper.succeed();
    }
}
