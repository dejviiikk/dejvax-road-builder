package cz.dejvax.roadbuilder;

import com.mojang.brigadier.CommandDispatcher;
import cz.dejvax.roadbuilder.manual.*;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import static net.minecraft.commands.Commands.*;
import static com.mojang.brigadier.arguments.StringArgumentType.*;
import static com.mojang.brigadier.arguments.IntegerArgumentType.*;

public final class ManualCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher,CommandBuildContext registry){
        var project=literal("project").executes(c->RoadCommands.execute(c,ManualConstruction::list))
            .then(literal("list").executes(c->RoadCommands.execute(c,ManualConstruction::list)))
            .then(literal("create").then(argument("name",greedyString()).executes(c->RoadCommands.execute(c,p->ManualConstruction.create(p,getString(c,"name"))))))
            .then(literal("select").then(argument("name",greedyString()).executes(c->RoadCommands.execute(c,p->ManualConstruction.select(p,getString(c,"name"))))))
            .then(literal("delete").then(literal("confirm").then(argument("name",greedyString()).executes(c->RoadCommands.execute(c,p->ManualConstruction.delete(p,getString(c,"name")))))))
            .then(literal("status").executes(c->RoadCommands.execute(c,ManualConstruction::report)))
            .then(literal("materials").executes(c->RoadCommands.execute(c,ManualConstruction::materialList)))
            .then(literal("opacity").then(argument("percent",integer(5,90)).executes(c->RoadCommands.execute(c,p->ManualConstruction.display(p,getInteger(c,"percent"),null)))))
            .then(literal("show").executes(c->RoadCommands.execute(c,p->ManualConstruction.display(p,null,true))))
            .then(literal("hide").executes(c->RoadCommands.execute(c,p->ManualConstruction.display(p,null,false))));
        var palette=literal("palette").then(literal("reset").executes(c->RoadCommands.execute(c,p->{ManualConstruction.resetPalette(p);RoadEditor.message(p,"Paleta dalšího projektu obnovena.");})));
        for(String role:new String[]{"asphalt","white","yellow","curb","sidewalk","shoulder","drain","crosswalk","stop","arrow","island","median","foundation"}){
            palette.then(literal(role).then(argument("block",BlockStateArgument.block(registry)).executes(c->RoadCommands.execute(c,p->
                ManualConstruction.palette(p,role,BlockStateArgument.getBlock(c,"block").getState())))));
        }
        dispatcher.register(literal("road").then(project).then(palette));
    }
    private ManualCommands(){}
}
