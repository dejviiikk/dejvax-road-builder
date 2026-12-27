package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.client.RoadBuilderClient;
import cz.dejvax.roadbuilder.manual.*;
import cz.dejvax.roadbuilder.road.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;

public class ManualClientGameTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context){
        net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave save;
        try(var world=context.worldBuilder().create()){
            save=world.getWorldSave();
            var connection=world.getConnection();
            connection.waitForChunksRender();
            world.getServer().runOnServer(server->{
                var player=connection.getServerPlayer();var level=player.level();player.setGameMode(GameType.CREATIVE);
                for(int x=-5;x<=18;x++)for(int z=-7;z<=7;z++){
                    level.setBlock(new BlockPos(x,62,z),Blocks.STONE.defaultBlockState(),3);
                    for(int y=63;y<=70;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);
                }
                var s=RoadEditor.session(player);s.settings=RoadSettings.preset("city");s.options=RoadOptions.defaults().with("foundation",0);
                RoadEditor.addPoint(player,new BlockPos(0,63,0));RoadEditor.addPoint(player,new BlockPos(14,63,0));
                ManualConstruction.create(player,"Ruční silnice");
                // Leave both a wrong material and a clearance obstacle for visible diagnostics.
                level.setBlock(new BlockPos(5,63,1),Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLUE).defaultBlockState(),3);
                level.setBlock(new BlockPos(8,64,0),Blocks.STONE.defaultBlockState(),3);
                player.getAbilities().flying=true;player.onUpdateAbilities();player.connection.teleport(7,66,8,180,35);
            });
            context.waitFor(mc->RoadBuilderClient.projectCount()==1,400);
            context.waitTicks(20);connection.waitForClientboundPackets();
            context.takeScreenshot("manual-roadbuilder-initial-view");
            context.waitFor(mc->RoadBuilderClient.renderedFrames>0&&RoadBuilderClient.lastGhostCount>0,200);
            context.waitFor(mc->RoadBuilderClient.lookedInfo().contains("Požadováno:"),200);
            context.takeScreenshot("manual-roadbuilder-40-percent");
            world.getServer().runOnServer(server->ManualConstruction.display(connection.getServerPlayer(),75,null));
            context.waitTicks(20);connection.waitForClientboundPackets();
            context.takeScreenshot("manual-roadbuilder-75-percent");
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();var s=RoadEditor.session(p);ManualConstruction.palette(p,"asphalt",Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.GRAY).defaultBlockState());
                s.points.clear();RoadEditor.addPoint(p,new BlockPos(0,63,5));RoadEditor.addPoint(p,new BlockPos(14,63,5));
                ManualConstruction.create(p,"Vanilla projekt");
            });
            context.waitFor(mc->RoadBuilderClient.projectCount()==2,400);
            context.waitTicks(20);context.takeScreenshot("manual-roadbuilder-two-projects");
            world.getServer().runOnServer(server->{ManualConstruction.display(connection.getServerPlayer(),null,false);ManualConstruction.select(connection.getServerPlayer(),"Ruční silnice");ManualConstruction.display(connection.getServerPlayer(),null,false);});
            context.waitFor(mc->RoadBuilderClient.projectCount()==0,400);
            world.getServer().runOnServer(server->ManualConstruction.display(connection.getServerPlayer(),null,true));
            context.waitFor(mc->RoadBuilderClient.projectCount()==1,400);
        }
        try(var reopened=save.open()){
            context.waitFor(mc->RoadBuilderClient.projectCount()==1,400);
            reopened.getServer().runOnServer(server->{
                var p=reopened.getConnection().getServerPlayer();
                if(ManualConstruction.store().owned(p.getUUID()).size()!=2 || ManualConstruction.selected(p).opacity()!=75)
                    throw new AssertionError("Projects or saved opacity were not restored after closing/reopening the world");
            });
            context.takeScreenshot("manual-roadbuilder-reopened-world");
        }
    }
}
