package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.automatic.*;
import cz.dejvax.roadbuilder.client.*;
import cz.dejvax.roadbuilder.manual.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

/** Real client -> network -> incremental scan -> geometry -> ghosts -> server writes -> history. */
public class AutomaticClientGameTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context){
        try(var world=context.worldBuilder().create()){
            var connection=world.getConnection();connection.waitForChunksRender();
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();p.setGameMode(GameType.CREATIVE);var level=p.level();
                for(int x=-72;x<=72;x++)for(int z=-72;z<=72;z++){
                    for(int y=57;y<=62;y++)level.setBlock(new BlockPos(x,y,z),Blocks.STONE.defaultBlockState(),3);
                    level.setBlock(new BlockPos(x,63,z),Blocks.GRASS_BLOCK.defaultBlockState(),3);
                    for(int y=64;y<=70;y++)level.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);
                }
                for(int x=-3;x<=3;x++)for(int z=-64;z<=64;z++)level.setBlock(new BlockPos(x,63,z),RoadBlocks.BLOCKS.get("asphalt_dark").defaultBlockState(),3);
                for(int x=-35;x<=-29;x++)for(int z=-48;z<=48;z++)level.setBlock(new BlockPos(x,63,z),Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK).defaultBlockState(),3);
                level.setBlock(new BlockPos(50,63,-50),Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK).defaultBlockState(),3);
                for(int x=36;x<=43;x++)for(int z=-48;z<=-41;z++)level.setBlock(new BlockPos(x,63,z),Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK).defaultBlockState(),3);
                for(int x=-56;x<=56;x+=8)for(int z=-56;z<=56;z+=8)if(Math.abs(x)>3)level.setBlock(new BlockPos(x,64,z),Blocks.SHORT_GRASS.defaultBlockState(),3);
                for(int x=36;x<=48;x++)for(int z=36;z<=48;z++)level.setBlock(new BlockPos(x,63,z),Blocks.WATER.defaultBlockState(),3);
                for(int x=20;x<=27;x++)for(int z=20;z<=27;z++)for(int y=64;y<=67;y++)level.setBlock(new BlockPos(x,y,z),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
                p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(0,68,0,180,35);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(RoadBlocks.AUTOMATIC_TOOL));
                RoadBlocks.AUTOMATIC_TOOL.use(level,p,net.minecraft.world.InteractionHand.MAIN_HAND);
            });
            context.waitFor(mc->mc.gui.screen() instanceof AutomaticScreen,200);
            context.runOnClient(mc->{if(AutomaticScreen.state.size()!=512)throw new AssertionError("Default area must be 512");});
            context.takeScreenshot("051-automatic-menu-default-512");
            context.runOnClient(mc->{if(mc.gui.screen().children().stream().anyMatch(c->c instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().equals("128")))throw new AssertionError("Advanced size choice leaked into the main menu");});
            context.clickScreenButton("roadbuilder.auto.scan");
            context.waitFor(mc->AutomaticScreen.state.phase().equals("preview"),2400);
            context.takeScreenshot("051-default-512-analysis");
            context.clickScreenButton("roadbuilder.auto.settings");context.clickScreenButton("128");context.waitTicks(4);
            context.clickScreenButton("roadbuilder.auto.material.STANDARD");context.waitTicks(4);
            context.runOnClient(mc->{if(!AutomaticScreen.state.material().equals("LIGHT"))throw new AssertionError("Material setting did not reach server");});
            context.clickScreenButton("roadbuilder.auto.back");context.clickScreenButton("roadbuilder.auto.scan");
            context.waitFor(mc->AutomaticScreen.state.phase().equals("preview"),1600);
            context.takeScreenshot("051-automatic-map-and-proposal");
            context.runOnClient(mc->{if(AutomaticScreen.state.counts()[7]<65||AutomaticScreen.state.counts()[2]<1500)throw new AssertionError("Vanilla road or ambiguous blocks not recognized");});
            byte[] firstMap=AutomaticScreen.state.map().clone();
            context.clickScreenButton("roadbuilder.auto.regenerate");context.waitTicks(5);context.waitFor(mc->AutomaticScreen.state.phase().equals("preview"),1600);
            context.runOnClient(mc->{if(Arrays.equals(firstMap,AutomaticScreen.state.map()))throw new AssertionError("Another proposal did not change the network");});
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();var level=p.level();System.out.println("AUTOMATIC SCAN DIAGNOSTIC counts="+Arrays.toString(AutomaticService.state(p).counts())+" road="+level.getBlockState(new BlockPos(0,63,0))+" height="+level.getChunkSource().getChunkNow(0,0).getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,0,0));});
            context.runOnClient(mc->{var s=AutomaticScreen.state;if(s.blocks()<100||s.connections()==0||s.counts()[3]==0||s.counts()[4]==0)throw new AssertionError("Missing road, water or structure analysis: "+s+" counts="+Arrays.toString(s.counts()));});
            context.clickScreenButton("roadbuilder.auto.manual");
            context.waitFor(mc->RoadBuilderClient.lastGhostCount>0,400);
            context.runOnClient(mc->{if(RoadBuilderClient.lastOutlineCount!=0)throw new AssertionError("Automatic preview contains outline noise");});
            context.takeScreenshot("051-automatic-world-preview");
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();if(!p.level().getBlockState(new BlockPos(16,63,0)).is(Blocks.GRASS_BLOCK))throw new AssertionError("Scan or preview modified terrain");AutomaticService.open(p);});
            context.waitFor(mc->mc.gui.screen() instanceof AutomaticScreen,200);
            context.clickScreenButton("roadbuilder.auto.build");context.waitTicks(4);
            world.getServer().runOnServer(server->{if(!read(server).all().isEmpty())throw new AssertionError("Build started before confirmation");});
            context.clickScreenButton("roadbuilder.auto.confirm");
            context.waitFor(mc->AutomaticScreen.state.history().stream().anyMatch(h->h.status().equals("BUILT")),1200);
            AtomicReference<BuildHistory.Build> built=new AtomicReference<>();
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();var b=read(server).all().getLast();built.set(b);
                if(b.entries().size()<100)throw new AssertionError("No road network built");Set<String> materials=new HashSet<>();
                for(var e:b.entries()){materials.add(e.state().split("\\[",2)[0]);if(!p.level().getBlockState(ManualConstruction.pos(e)).equals(ManualConstruction.state(e.state())))throw new AssertionError("Missing built cell");}
                for(String id:List.of("asphalt_light","curb","sidewalk_tiles","white_marking_light"))if(!materials.contains("dejvax_road_builder:"+id))throw new AssertionError("Missing street material "+id);
                if(!p.level().getBlockState(new BlockPos(20,64,20)).is(Blocks.DIAMOND_BLOCK)||!p.level().getBlockState(new BlockPos(0,63,0)).is(RoadBlocks.BLOCKS.get("asphalt_dark")))throw new AssertionError("Existing structure or road destroyed");
                for(int x=-35;x<=-29;x++)for(int z=-48;z<=48;z++)if(!p.level().getBlockState(new BlockPos(x,63,z)).is(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK)))throw new AssertionError("Vanilla road overwritten");
                if(!p.level().getBlockState(new BlockPos(50,63,-50)).is(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK))||!p.level().getBlockState(new BlockPos(40,63,-44)).is(Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.BLACK)))throw new AssertionError("Uncertain concrete overwritten");
            });
            context.clickScreenButton("roadbuilder.auto.close");context.waitTicks(10);context.takeScreenshot("050-automatic-built-network");
            world.getServer().runOnServer(server->AutomaticService.open(connection.getServerPlayer()));context.waitFor(mc->mc.gui.screen() instanceof AutomaticScreen,200);
            context.clickScreenButton("roadbuilder.auto.settings");context.clickScreenButton("roadbuilder.auto.history");context.takeScreenshot("051-automatic-history");
            clickContaining(context,"Undo");context.waitFor(mc->AutomaticScreen.state.history().stream().anyMatch(h->h.id().equals(built.get().id())&&h.status().equals("UNDONE")),1200);
            assertOriginal(world,built.get());context.waitTicks(4);clickContaining(context,"Redo");
            context.waitFor(mc->AutomaticScreen.state.history().stream().anyMatch(h->h.status().equals("BUILT")),1200);
            // External edits must survive Undo and become explicit history conflicts.
            world.getServer().runOnServer(server->{var e=built.get().entries().stream().filter(v->!v.state().equals(v.original())).findFirst().orElseThrow();connection.getServerPlayer().level().setBlock(ManualConstruction.pos(e),Blocks.GOLD_BLOCK.defaultBlockState(),3);});
            context.waitTicks(4);clickContaining(context,"Undo");context.waitFor(mc->AutomaticScreen.state.history().stream().anyMatch(h->h.status().equals("CONFLICT")),1200);
            world.getServer().runOnServer(server->{var e=built.get().entries().stream().filter(v->!v.state().equals(v.original())).findFirst().orElseThrow();var level=connection.getServerPlayer().level();if(!level.getBlockState(ManualConstruction.pos(e)).is(Blocks.GOLD_BLOCK))throw new AssertionError("Undo destroyed an external edit");level.setBlock(ManualConstruction.pos(e),ManualConstruction.state(e.original()),3);});
            context.waitTicks(4);clickContaining(context,"Undo");context.waitFor(mc->AutomaticScreen.state.history().stream().allMatch(h->h.status().equals("UNDONE")),1200);assertOriginal(world,built.get());
            context.clickScreenButton("roadbuilder.auto.back");context.waitTicks(4);
            context.clickScreenButton("roadbuilder.auto.back");
            context.clickScreenButton("roadbuilder.auto.scan");context.waitFor(mc->AutomaticScreen.state.phase().equals("preview"),1600);
            context.clickScreenButton("roadbuilder.auto.build");context.clickScreenButton("roadbuilder.auto.confirm");context.waitTicks(5);
            context.clickScreenButton("roadbuilder.auto.cancel");
            context.waitFor(mc->AutomaticScreen.state.history().size()==2&&AutomaticScreen.state.history().stream().allMatch(h->h.status().equals("UNDONE")),1600);
            world.getServer().runOnServer(server->{for(var b:read(server).all())for(var e:b.entries())if(!connection.getServerPlayer().level().getBlockState(ManualConstruction.pos(e)).equals(ManualConstruction.state(e.original())))throw new AssertionError("Cancel did not roll back");});
            // Simulate process interruption by discarding all volatile builder state mid-build.
            context.waitTicks(4);context.clickScreenButton("roadbuilder.auto.scan");context.waitFor(mc->AutomaticScreen.state.phase().equals("preview"),1600);
            context.clickScreenButton("roadbuilder.auto.build");context.clickScreenButton("roadbuilder.auto.confirm");context.waitTicks(5);
            world.getServer().runOnServer(AutomaticService::start);context.waitTicks(160);
            world.getServer().runOnServer(server->{var h=read(server);if(h.all().size()!=3||h.all().stream().anyMatch(b->!b.status().equals("UNDONE")))throw new AssertionError("Restart recovery failed");for(var b:h.all())for(var e:b.entries())if(!connection.getServerPlayer().level().getBlockState(ManualConstruction.pos(e)).equals(ManualConstruction.state(e.original())))throw new AssertionError("Recovery lost original terrain");AutomaticService.open(connection.getServerPlayer());});
            context.waitTicks(4);context.takeScreenshot("050-automatic-rollback-recovered");
            // Missing chunk positions are never classified as free land.
            context.runOnClient(mc->AutomaticScreen.action("size",512,""));context.waitTicks(4);context.runOnClient(mc->AutomaticScreen.action("scan",512,""));
            context.waitFor(mc->AutomaticScreen.state.phase().equals("preview")||AutomaticScreen.state.message().equals("no_route"),2400);
            context.runOnClient(mc->{if(AutomaticScreen.state.counts()[0]==0)throw new AssertionError("Expected unknown chunks in 512 area");});
            context.runOnClient(mc->AutomaticScreen.action("cancel",512,""));context.waitTicks(4);
            // Opening the loading confirmation must not start loading. Confirmation uses async tickets.
            context.runOnClient(mc->AutomaticScreen.action("size",128,""));context.waitTicks(4);
            context.clickScreenButton("roadbuilder.auto.settings");context.clickScreenButton("roadbuilder.auto.load");context.waitTicks(4);
            context.runOnClient(mc->{if(AutomaticScreen.state.phase().equals("loading"))throw new AssertionError("Chunks loaded before consent");});
            context.takeScreenshot("050-chunk-loading-confirmation");context.clickScreenButton("roadbuilder.auto.confirm");
            context.waitFor(mc->AutomaticScreen.state.phase().equals("preview"),2400);
            context.runOnClient(mc->AutomaticScreen.action("cancel",128,""));context.waitTicks(4);
            // A fully water-blocked area must explain the failure and offer no Build action.
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();for(int x=-64;x<64;x++)for(int z=-64;z<64;z++){for(int y=64;y<=70;y++)p.level().setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);p.level().setBlock(new BlockPos(x,63,z),Blocks.WATER.defaultBlockState(),3);}});
            context.clickScreenButton("roadbuilder.auto.back");context.clickScreenButton("roadbuilder.auto.scan");
            context.waitFor(mc->AutomaticScreen.state.message().equals("no_route"),1600);
            context.runOnClient(mc->{if(AutomaticScreen.state.counts()[3]!=128*128)throw new AssertionError("Water diagnostic missing");if(mc.gui.screen().children().stream().anyMatch(c->c instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().equals(net.minecraft.network.chat.Component.translatable("roadbuilder.auto.build"))))throw new AssertionError("Build offered without a route");});
            context.takeScreenshot("051-no-road-water-explanation");
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();p.setGameMode(GameType.SURVIVAL);AutomaticService.handle(p,new AutomaticPackets.Action("scan",128,""));if(!AutomaticService.state(p).message().equals("permission"))throw new AssertionError("Survival automatic scan was authorized");});
        }
    }
    private static BuildHistory read(net.minecraft.server.MinecraftServer server){try{return new BuildHistory(server.getWorldPath(LevelResource.ROOT).resolve("dejvax-road-builder/automatic-history.json"));}catch(java.io.IOException e){throw new RuntimeException(e);}}
    private static void clickContaining(ClientGameTestContext context,String text){context.runOnClient(mc->{var button=mc.gui.screen().children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button b&&b.active&&b.getMessage().getString().contains(text)).map(c->(net.minecraft.client.gui.components.Button)c).findFirst().orElseThrow();button.onPress(new net.minecraft.client.input.MouseButtonInfo(0,0));});context.clickScreenButton("roadbuilder.auto.confirm");}
    private static void assertOriginal(net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext world,BuildHistory.Build b){world.getServer().runOnServer(server->{var level=world.getConnection().getServerPlayer().level();for(var e:b.entries())if(!level.getBlockState(ManualConstruction.pos(e)).equals(ManualConstruction.state(e.original())))throw new AssertionError("Undo lost exact original state");});}
}
