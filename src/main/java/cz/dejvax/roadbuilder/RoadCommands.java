package cz.dejvax.roadbuilder;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import cz.dejvax.roadbuilder.road.RoadSettings;
import cz.dejvax.roadbuilder.road.RoadOptions;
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
        try { RoadEditor.requirePlanner(player); action.run(player); return 1; }
        catch (IllegalArgumentException e) { context.getSource().sendFailure(Component.literal(e.getMessage())); return 0; }
    }
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = literal("road")
            .executes(c -> execute(c, RoadCommands::panel))
            .then(literal("tool").executes(c -> execute(c, p -> {
                if (!p.getInventory().add(new ItemStack(RoadBlocks.TOOL))) throw new IllegalArgumentException("Uvolni místo v inventáři.");
                RoadEditor.message(p, "Pravým kliknutím vyber povrchový blok začátku a konce; další kliknutí přidá lom trasy. Shift + pravé kliknutí otevře editor.");
            })))
            .then(literal("point").then(argument("pos", BlockPosArgument.blockPos()).executes(c -> execute(c, p -> {
                try { RoadEditor.addPoint(p, BlockPosArgument.getLoadedBlockPos(c, "pos")); }
                catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { throw new IllegalArgumentException(e.getMessage()); }
            }))))
            .then(literal("clear").executes(c -> execute(c, p -> { var s = RoadEditor.session(p); s.points.clear(); s.staged.clear(); s.attachments.clear(); s.invalidate(); RoadEditor.message(p, "Celá síť vymazána; nastavení zachováno."); })))
            .then(literal("new").executes(c -> execute(c, p -> { var s=RoadEditor.session(p);s.points.clear();s.invalidate();panel(p); })))
            .then(literal("stage").executes(c -> execute(c,RoadEditor::stage)))
            .then(literal("unstage").executes(c -> execute(c,p->{var s=RoadEditor.session(p);if(!s.staged.isEmpty())s.staged.removeLast();s.invalidate();panel(p);})))
            .then(literal("detach").executes(c -> execute(c,p->{var s=RoadEditor.session(p);s.attachments.clear();s.invalidate();panel(p);})))
            .then(literal("attach").then(argument("pos",BlockPosArgument.blockPos()).executes(c->execute(c,p->{
                try {RoadEditor.attach(p,BlockPosArgument.getLoadedBlockPos(c,"pos"));}
                catch(com.mojang.brigadier.exceptions.CommandSyntaxException e){throw new IllegalArgumentException(e.getMessage());}
            }))))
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
        root.then(marking);
        var mode=literal("mode");
        for(var value:RoadOptions.Mode.values())mode.then(literal(value.name().toLowerCase(java.util.Locale.ROOT)).executes(c->execute(c,p->{
            var s=RoadEditor.session(p);s.options=s.options.mode(value);s.invalidate();panel(p);
        })));
        root.then(mode);
        String[] fields={"curve","max_grade","slope","end_width","median","radius","foundation"};
        int[] minima={0,1,-50,0,0,8,0},maxima={32,50,50,21,3,40,16};
        for(int i=0;i<fields.length;i++) {
            String field=fields[i];
            root.then(literal(field).then(argument("value",integer(minima[i],maxima[i])).executes(c->execute(c,p->{
                var s=RoadEditor.session(p);s.options=s.options.with(field,getInteger(c,"value"));s.invalidate();panel(p);
            }))));
        }
        for(String field:new String[]{"crossings","turn_lanes","islands","earthworks"}) {
            var toggle=literal(field);
            for(String value:new String[]{"on","off"})toggle.then(literal(value).executes(c->execute(c,p->{
                var s=RoadEditor.session(p);s.options=s.options.with(field,value.equals("on")?1:0);s.invalidate();panel(p);
            })));
            root.then(toggle);
        }
        dispatcher.register(root);
    }
    static MutableComponent button(String label, String command, boolean suggest) {
        return Component.literal("[" + label + "] ").withStyle(style -> style.withColor(ChatFormatting.AQUA)
            .withClickEvent(suggest ? new ClickEvent.SuggestCommand(command) : new ClickEvent.RunCommand(command)));
    }
    public static void panel(ServerPlayer p) {
        var s = RoadEditor.session(p); var o = s.settings;
        RoadEditor.message(p, "Road Builder • 0.3.0 BETA • Ruční výstavba • " + s.points.size() + "/16 bodů • "+s.staged.size()+" tras + "+s.attachments.size()+" napojení");
        p.sendSystemMessage(button("ULOŽIT RUČNÍ PROJEKT","/road project create ",true).append(button("Projekty","/road project list",false))
            .append(button("Materiály","/road project materials",false)).append(button("Postup","/road project status",false)).append(button("Krytí náhledu","/road project opacity ",true)));
        p.sendSystemMessage(button("Vanilla asfalt","/road palette asphalt minecraft:gray_concrete",false).append(button("Vanilla obruby","/road palette curb minecraft:smooth_stone",false))
            .append(button("Vanilla chodník","/road palette sidewalk minecraft:stone_bricks",false)).append(button("Výchozí paleta","/road palette reset",false)));
        var advanced=s.options;
        p.sendSystemMessage(Component.literal("Režim: "+advanced.mode()+" ").append(button("Trasa","/road mode road",false)).append(button("T","/road mode t",false))
            .append(button("X","/road mode x",false)).append(button("Kruháč","/road mode roundabout",false)));
        p.sendSystemMessage(button("Zatáčka: "+advanced.curveRadius(),"/road curve ",true).append(button("Max sklon %: "+advanced.maxGrade(),"/road max_grade ",true))
            .append(button("Sklon %: "+advanced.slope(),"/road slope ",true)).append(button("Koncová šířka: "+advanced.endWidth(),"/road end_width ",true)).append(button("Poloměr kruháče: "+advanced.roundaboutRadius(),"/road radius ",true)));
        p.sendSystemMessage(button("Přechody: "+advanced.crossings(),"/road crossings "+(advanced.crossings()?"off":"on"),false)
            .append(button("Odbočovací pruhy: "+advanced.turnLanes(),"/road turn_lanes "+(advanced.turnLanes()?"off":"on"),false))
            .append(button("Ostrůvky: "+advanced.islands(),"/road islands "+(advanced.islands()?"off":"on"),false)).append(button("Dělicí pás: "+advanced.median(),"/road median ",true)));
        p.sendSystemMessage(button("Zemní práce: "+advanced.earthworks(),"/road earthworks "+(advanced.earthworks()?"off":"on"),false)
            .append(button("Hloubka podloží: "+advanced.foundationDepth(),"/road foundation ",true)));
        p.sendSystemMessage(Component.literal("Typ: ").append(button("Vesnická", "/road preset village", false)).append(button("Jednosměrka", "/road preset one_way", false))
            .append(button("Městská", "/road preset city", false)).append(button("Dvouproudá", "/road preset two_lane", false)).append(button("Obytná", "/road preset residential", false)));
        p.sendSystemMessage(button("Vozovka: " + o.width(), "/road width ", true).append(button("Pruhy: " + o.lanes(), "/road lanes ", true)).append(button("Chodník: " + o.sidewalk(), "/road sidewalk ", true)));
        p.sendSystemMessage(Component.literal("Asfalt: " + o.material() + " ").append(button("Tmavý", "/road material dark", false)).append(button("Běžný", "/road material standard", false)).append(button("Světlý", "/road material light", false)));
        p.sendSystemMessage(Component.literal("Značení: " + o.marking() + " ").append(button("Bílé", "/road marking white", false)).append(button("Žluté", "/road marking yellow", false)).append(button("Bez", "/road marking none", false)));
        p.sendSystemMessage(button("Nástroj", "/road tool", false).append(button("Zpět bod", "/road back", false)).append(button("Vymazat", "/road clear", false))
            .append(button("Auto náhled (Creative OP)", "/road preview", false)).append(button("Auto postavit (Creative OP)", "/road build", false)).append(button("Vrátit auto stavbu", "/road undo", false)));
        p.sendSystemMessage(button("Přidat trasu do sítě","/road stage",false).append(button("Odebrat trasu","/road unstage",false))
            .append(button("Nové body","/road new",false)).append(button("Připojit cestu","/road attach ",true)).append(button("Odpojit cesty","/road detach",false)));
        RoadEditor.message(p,"Trasa: body ve směru jízdy; sklon 0 sleduje jejich výšky. Křižovatka: nejprve střed, pak směr/délka automatických ramen, nebo všechny konce ramen.");
    }
    private RoadCommands() {}
}
