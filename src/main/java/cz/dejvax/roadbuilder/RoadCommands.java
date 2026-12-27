package cz.dejvax.roadbuilder;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import cz.dejvax.roadbuilder.road.RoadSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import static net.minecraft.commands.Commands.*;
import static com.mojang.brigadier.arguments.IntegerArgumentType.*;

public final class RoadCommands {
    @FunctionalInterface interface Action { void run(ServerPlayer player); }
    static int execute(CommandContext<CommandSourceStack> context, Action action) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        try { RoadEditor.requireBuilder(player); action.run(player); return 1; }
        catch (IllegalArgumentException e) { context.getSource().sendFailure(Component.literal(e.getMessage())); return 0; }
    }
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = literal("road").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .executes(c -> execute(c, RoadCommands::panel))
            .then(literal("tool").executes(c -> execute(c, p -> {
                if (!p.getInventory().add(new ItemStack(RoadBlocks.TOOL))) throw new IllegalArgumentException("Uvolni místo v inventáři.");
                RoadEditor.message(p, "Pravým kliknutím vyber povrchový blok začátku a konce; další kliknutí přidá lom trasy. Shift + pravé kliknutí otevře editor.");
            })))
            .then(literal("point").then(argument("pos", BlockPosArgument.blockPos()).executes(c -> execute(c, p -> {
                try { RoadEditor.addPoint(p, BlockPosArgument.getLoadedBlockPos(c, "pos")); }
                catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { throw new IllegalArgumentException(e.getMessage()); }
            }))))
            .then(literal("clear").executes(c -> execute(c, p -> { var s = RoadEditor.session(p); s.points.clear(); s.invalidate(); RoadEditor.message(p, "Výběr vymazán."); })))
            .then(literal("back").executes(c -> execute(c, p -> { var s = RoadEditor.session(p); if (!s.points.isEmpty()) s.points.removeLast(); s.invalidate(); panel(p); })))
            .then(literal("preview").executes(c -> execute(c, RoadEditor::preview)))
            .then(literal("build").executes(c -> execute(c, RoadEditor::build)))
            .then(literal("undo").executes(c -> execute(c, RoadEditor::undo)));
        var preset = literal("preset");
        for (String name : new String[]{"village", "one_way", "city", "two_lane", "residential"}) {
            preset.then(literal(name).executes(c -> execute(c, p -> { var s = RoadEditor.session(p); s.settings = RoadSettings.preset(name); s.invalidate(); panel(p); })));
        }
        root.then(preset);
        for (String field : new String[]{"width", "lanes", "sidewalk"}) {
            root.then(literal(field).then(argument("value", integer(field.equals("sidewalk") ? 0 : 1, field.equals("width") ? 21 : field.equals("lanes") ? 4 : 6))
                .executes(c -> execute(c, p -> {
                    var s = RoadEditor.session(p); var old = s.settings; int value = getInteger(c, "value");
                    s.settings = new RoadSettings(field.equals("width") ? value : old.width(), field.equals("lanes") ? value : old.lanes(), field.equals("sidewalk") ? value : old.sidewalk(), old.material(), old.marking());
                    s.invalidate(); panel(p);
                }))));
        }
        var material = literal("material");
        for (var value : RoadSettings.Material.values()) material.then(literal(value.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> execute(c, p -> {
            var s = RoadEditor.session(p); var o = s.settings; s.settings = new RoadSettings(o.width(), o.lanes(), o.sidewalk(), value, o.marking()); s.invalidate(); panel(p);
        })));
        root.then(material);
        var marking = literal("marking");
        for (var value : RoadSettings.Marking.values()) marking.then(literal(value.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> execute(c, p -> {
            var s = RoadEditor.session(p); var o = s.settings; s.settings = new RoadSettings(o.width(), o.lanes(), o.sidewalk(), o.material(), value); s.invalidate(); panel(p);
        })));
        root.then(marking); dispatcher.register(root);
    }
    static MutableComponent button(String label, String command, boolean suggest) {
        return Component.literal("[" + label + "] ").withStyle(style -> style.withColor(ChatFormatting.AQUA)
            .withClickEvent(suggest ? new ClickEvent.SuggestCommand(command) : new ClickEvent.RunCommand(command)));
    }
    public static void panel(ServerPlayer p) {
        var s = RoadEditor.session(p); var o = s.settings;
        RoadEditor.message(p, "Dejvax Road Builder • 0.1.0 ALPHA • " + s.points.size() + "/16 bodů");
        p.sendSystemMessage(Component.literal("Typ: ").append(button("Vesnická", "/road preset village", false)).append(button("Jednosměrka", "/road preset one_way", false))
            .append(button("Městská", "/road preset city", false)).append(button("Dvouproudá", "/road preset two_lane", false)).append(button("Obytná", "/road preset residential", false)));
        p.sendSystemMessage(button("Vozovka: " + o.width(), "/road width ", true).append(button("Pruhy: " + o.lanes(), "/road lanes ", true)).append(button("Chodník: " + o.sidewalk(), "/road sidewalk ", true)));
        p.sendSystemMessage(Component.literal("Asfalt: " + o.material() + " ").append(button("Tmavý", "/road material dark", false)).append(button("Běžný", "/road material standard", false)).append(button("Světlý", "/road material light", false)));
        p.sendSystemMessage(Component.literal("Značení: " + o.marking() + " ").append(button("Bílé", "/road marking white", false)).append(button("Žluté", "/road marking yellow", false)).append(button("Bez", "/road marking none", false)));
        p.sendSystemMessage(button("Nástroj", "/road tool", false).append(button("Zpět bod", "/road back", false)).append(button("Vymazat", "/road clear", false))
            .append(button("NÁHLED", "/road preview", false)).append(button("POSTAVIT", "/road build", false)).append(button("Vrátit stavbu", "/road undo", false)));
    }
    private RoadCommands() {}
}
