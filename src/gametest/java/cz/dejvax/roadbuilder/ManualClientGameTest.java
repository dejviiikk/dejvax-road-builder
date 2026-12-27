package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.client.RoadBuilderClient;
import cz.dejvax.roadbuilder.client.StudioScreen;
import cz.dejvax.roadbuilder.studio.StudioService;
import net.minecraft.client.gui.components.EditBox;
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
            world.getServer().runOnServer(server->{
                var p=connection.getServerPlayer();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(RoadBlocks.TOOL));
                RoadBlocks.TOOL.use(p.level(),p,net.minecraft.world.InteractionHand.MAIN_HAND);
            });
            context.waitFor(mc->mc.gui.screen() instanceof StudioScreen,200);
            context.takeScreenshot("studio-project-list");
            context.clickScreenButton("Nový plán");context.waitTicks(5);
            context.clickScreenButton("Trasa (0 bodů)");context.clickScreenButton("Začátek");context.waitTicks(5);
            world.getServer().runOnServer(server->{StudioService.click(connection.getServerPlayer(),new BlockPos(0,63,-4));StudioService.click(connection.getServerPlayer(),new BlockPos(14,63,-4));});
            context.waitFor(mc->mc.gui.screen() instanceof StudioScreen&&StudioScreen.state.points().size()==2,200);
            context.clickScreenButton("Návrh");context.clickScreenButton("Trasa (2 bodů)");context.clickScreenButton("Průjezdní bod");context.waitTicks(5);
            world.getServer().runOnServer(server->{StudioService.click(connection.getServerPlayer(),new BlockPos(7,63,-2));StudioService.open(connection.getServerPlayer());});
            context.waitFor(mc->mc.gui.screen() instanceof StudioScreen&&StudioScreen.state.points().size()==3,200);
            context.clickScreenButton("Návrh");context.clickScreenButton("Šířky");context.takeScreenshot("studio-road-dimensions");
            context.clickScreenButton("Návrh");context.clickScreenButton("Materiály");context.clickScreenButton("Asfalt");
            setText(context,"minecraft:gray_concrete");context.waitTicks(5);context.takeScreenshot("studio-block-picker");context.clickScreenButton("");
            context.waitFor(mc->"minecraft:gray_concrete".equals(StudioScreen.state.palette().get("asphalt")),200);
            context.clickScreenButton("Návrh");setText(context,"Studio test");context.clickScreenButton("Uložit plán");
            context.waitFor(mc->StudioScreen.state.projects().size()==3&&StudioScreen.state.editing()!=null,400);
            context.waitFor(mc->RoadBuilderClient.projectCount()==2,400);
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();var project=ManualConstruction.selected(p);if(project.design()==null||project.design().routes().getLast().points().size()!=3||!project.materials().containsKey("minecraft:gray_concrete"))throw new AssertionError("Studio did not persist route and material");if(!p.level().getBlockState(new BlockPos(0,63,-4)).isAir())throw new AssertionError("Studio built a world block");});
            context.clickScreenButton("Materiál / postup");context.waitTicks(5);context.takeScreenshot("studio-materials-and-progress");
            context.clickScreenButton("Projekty");context.clickScreenButton("Přejmenovat");setText(context,"Studio renamed");context.clickScreenButton("Uložit název");
            context.waitFor(mc->StudioScreen.state.projects().stream().anyMatch(p->p.name().equals("Studio renamed")),200);
            context.clickScreenButton("Pozastavit");context.waitFor(mc->StudioScreen.state.projects().stream().anyMatch(p->p.name().equals("Studio renamed")&&p.paused()),200);
            context.waitFor(mc->RoadBuilderClient.projectCount()==1,400);context.takeScreenshot("studio-paused-project");
            context.clickScreenButton("Pokračovat");context.waitTicks(5);context.waitFor(mc->RoadBuilderClient.projectCount()==2,400);
            context.clickScreenButton("Upravit");context.waitTicks(5);context.clickScreenButton("Trasa (3 bodů)");context.takeScreenshot("studio-edit-restored-route");
            context.clickScreenButton("Projekty");context.clickScreenButton("Odstranit");context.clickScreenButton("Potvrdit smazání");
            context.waitFor(mc->StudioScreen.state.projects().size()==2,200);context.clickScreenButton("Zavřít");
            var legacySnapshot=new java.util.concurrent.atomic.AtomicReference<Blueprint>();
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();var old=ManualConstruction.store().find(p.getUUID(),"Vanilla projekt");var legacy=new Blueprint(old.id(),old.owner(),old.name(),old.dimension(),old.opacity(),old.visible(),old.entries());legacySnapshot.set(legacy);ManualConstruction.update(p,legacy);ManualConstruction.select(p,legacy.name());StudioService.open(p);});
            context.waitFor(mc->mc.gui.screen() instanceof StudioScreen,200);context.clickScreenButton("Upravit");context.waitTicks(5);
            context.clickScreenButton("Materiál / postup");context.waitTicks(5);
            for(int page=0;page<16;page++){
                boolean found=context.computeOnClient(mc->{String prefix=Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.GRAY).getName().getString();return mc.gui.screen().children().stream().anyMatch(c->c instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().startsWith(prefix));});
                if(found)break;context.clickScreenButton(">");
            }
            context.takeScreenshot("studio-legacy-material-list");
            context.runOnClient(mc->{String prefix=Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.GRAY).getName().getString();var button=mc.gui.screen().children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().startsWith(prefix)).map(c->(net.minecraft.client.gui.components.Button)c).findFirst().orElseThrow();button.onPress(new net.minecraft.client.input.MouseButtonInfo(0,0));});
            setText(context,"minecraft:stone_bricks");context.waitTicks(5);context.clickScreenButton("");context.waitTicks(5);
            context.clickScreenButton("Návrh");context.clickScreenButton("Uložit plán");context.waitTicks(5);
            world.getServer().runOnServer(server->{var p=connection.getServerPlayer();var old=legacySnapshot.get();var actual=ManualConstruction.store().find(p.getUUID(),old.name());if(actual.design()!=null||actual.entries().size()!=old.entries().size())throw new AssertionError("Legacy edit changed geometry");for(int i=0;i<old.entries().size();i++){var before=old.entries().get(i);var after=actual.entries().get(i);if(!before.position().equals(after.position())||!before.original().equals(after.original())||!after.state().equals(before.state().startsWith("minecraft:gray_concrete")?"minecraft:stone_bricks":before.state()))throw new AssertionError("Legacy edit lost exact original positions or states");}});
            context.takeScreenshot("studio-legacy-material-edit");context.clickScreenButton("Zavřít");
            world.getServer().runOnServer(server->ManualConstruction.select(connection.getServerPlayer(),"Ruční silnice"));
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
    private static void setText(ClientGameTestContext context,String value){context.runOnClient(mc->{var screen=mc.gui.screen();var box=screen.children().stream().filter(c->c instanceof EditBox).map(c->(EditBox)c).findFirst().orElseThrow();box.setValue(value);});}
}
