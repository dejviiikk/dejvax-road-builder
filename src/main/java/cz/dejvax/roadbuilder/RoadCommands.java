package cz.dejvax.roadbuilder;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import cz.dejvax.roadbuilder.road.*;
import cz.dejvax.roadbuilder.studio.StudioService;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import static net.minecraft.commands.Commands.*;
import static com.mojang.brigadier.arguments.IntegerArgumentType.*;

/** Command aliases remain for older workflows; the normal interaction is the Studio screen. */
public final class RoadCommands {
    @FunctionalInterface interface Action{void run(ServerPlayer player);}
    static int execute(CommandContext<CommandSourceStack> context,Action action)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        var p=context.getSource().getPlayerOrException();
        try{RoadEditor.requirePlanner(p);action.run(p);return 1;}
        catch(IllegalArgumentException e){context.getSource().sendFailure(Component.literal(e.getMessage()));return 0;}
    }
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher){
        var root=literal("road").executes(c->execute(c,StudioService::open))
            .then(literal("tool").executes(c->execute(c,p->{if(!p.getInventory().add(new ItemStack(RoadBlocks.TOOL)))throw new IllegalArgumentException("Uvolni místo v inventáři.");StudioService.open(p);})))
            .then(literal("point").then(argument("pos",BlockPosArgument.blockPos()).executes(c->execute(c,p->{
                try{RoadEditor.addPoint(p,BlockPosArgument.getLoadedBlockPos(c,"pos"));}catch(com.mojang.brigadier.exceptions.CommandSyntaxException e){throw new IllegalArgumentException(e.getMessage());}
            }))))
            .then(literal("clear").executes(c->execute(c,RoadEditor::clear)))
            .then(literal("stage").executes(c->execute(c,RoadEditor::stage)))
            .then(literal("back").executes(c->execute(c,p->{var s=RoadEditor.session(p);if(!s.points.isEmpty())s.points.removeLast();})))
            .then(literal("unstage").executes(c->execute(c,p->{var s=RoadEditor.session(p);if(!s.staged.isEmpty())s.staged.removeLast();})))
            .then(literal("detach").executes(c->execute(c,p->RoadEditor.session(p).attachments.clear())))
            .then(literal("attach").then(argument("pos",BlockPosArgument.blockPos()).executes(c->execute(c,p->{
                try{RoadEditor.attach(p,BlockPosArgument.getLoadedBlockPos(c,"pos"));}catch(com.mojang.brigadier.exceptions.CommandSyntaxException e){throw new IllegalArgumentException(e.getMessage());}
            }))));
        var presets=literal("preset");
        for(String preset:new String[]{"village","one_way","city","two_lane","residential"})presets.then(literal(preset).executes(c->execute(c,p->RoadEditor.session(p).settings=RoadSettings.preset(preset))));
        root.then(presets);
        var material=literal("material");
        for(var value:RoadSettings.Material.values())material.then(literal(value.name().toLowerCase(java.util.Locale.ROOT)).executes(c->execute(c,p->{var s=RoadEditor.session(p);var r=s.settings;s.settings=new RoadSettings(r.width(),r.lanes(),r.sidewalk(),value,r.marking(),r.curbs());})));
        root.then(material);
        var marking=literal("marking");
        for(var value:RoadSettings.Marking.values())marking.then(literal(value.name().toLowerCase(java.util.Locale.ROOT)).executes(c->execute(c,p->{var s=RoadEditor.session(p);var r=s.settings;s.settings=new RoadSettings(r.width(),r.lanes(),r.sidewalk(),r.material(),value,r.curbs());})));
        root.then(marking);
        var mode=literal("mode");
        for(var value:RoadOptions.Mode.values())mode.then(literal(value.name().toLowerCase(java.util.Locale.ROOT)).executes(c->execute(c,p->{var s=RoadEditor.session(p);s.options=s.options.mode(value);})));
        root.then(mode);
        for(String field:new String[]{"curve","max_grade","slope","end_width","median","radius","foundation"})root.then(literal(field).then(argument("value",integer(-50,50)).executes(c->execute(c,p->{var s=RoadEditor.session(p);s.options=s.options.with(field,getInteger(c,"value"));}))));
        for(String field:new String[]{"crossings","turn_lanes","islands"}){var toggle=literal(field);for(String value:new String[]{"on","off"})toggle.then(literal(value).executes(c->execute(c,p->{var s=RoadEditor.session(p);s.options=s.options.with(field,value.equals("on")?1:0);})));root.then(toggle);}
        for(String field:new String[]{"width","lanes","sidewalk","curbs"}){
            root.then(literal(field).then(argument("value",integer(0,21)).executes(c->execute(c,p->{
                var s=RoadEditor.session(p);var o=s.settings;int v=getInteger(c,"value");
                s.settings=new RoadSettings(field.equals("width")?v:o.width(),field.equals("lanes")?v:o.lanes(),field.equals("sidewalk")?v:o.sidewalk(),o.material(),o.marking(),field.equals("curbs")?v:o.curbs());
            }))));
        }
        dispatcher.register(root);
    }
    public static void panel(ServerPlayer p){StudioService.open(p);}
    private RoadCommands(){}
}
