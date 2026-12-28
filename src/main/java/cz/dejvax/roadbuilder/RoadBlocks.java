package cz.dejvax.roadbuilder;

import cz.dejvax.roadbuilder.road.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.Direction;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class RoadBlocks {
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static Item TOOL;
    public static Item AUTOMATIC_TOOL;
    public static CreativeModeTab TAB;
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(RoadBuilder.ID, path); }
    public static void initialize() {
        for (String shade : List.of("dark", "standard", "light")) {
            register("asphalt_" + shade, false);
            register("white_marking_" + shade, true);
            register("yellow_marking_" + shade, true);
            register("crosswalk_" + shade, true);
            register("stop_line_" + shade, true);
            register("turn_arrow_" + shade, false);
        }
        for (String name : List.of("curb", "sidewalk_tiles", "shoulder", "storm_drain")) register(name, false);
        register("traffic_island", false);
        register("median_strip", false);
        var toolKey = ResourceKey.create(Registries.ITEM, id("road_editor"));
        TOOL = Registry.register(BuiltInRegistries.ITEM, toolKey, new RoadDesignTool(new Item.Properties().setId(toolKey).stacksTo(1)));
        var automaticKey = ResourceKey.create(Registries.ITEM, id("automatic_road_builder"));
        AUTOMATIC_TOOL = Registry.register(BuiltInRegistries.ITEM, automaticKey, new cz.dejvax.roadbuilder.automatic.AutomaticTool(new Item.Properties().setId(automaticKey).stacksTo(1)));
        TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("road_builder"),
            FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.dejvax_road_builder"))
                .icon(() -> BLOCKS.get("asphalt_dark").asItem().getDefaultInstance())
                .displayItems((parameters, output) -> creativeItems().forEach(output::accept))
                .build());
    }
    public static List<Item> creativeItems() {
        LinkedHashSet<Item> ordered = new LinkedHashSet<>();
        ordered.add(TOOL);
        ordered.add(AUTOMATIC_TOOL);
        for (String kind : List.of("asphalt", "white_marking", "yellow_marking", "stop_line", "crosswalk", "turn_arrow"))
            for (String shade : List.of("dark", "standard", "light")) ordered.add(BLOCKS.get(kind + "_" + shade).asItem());
        for (String kind : List.of("curb", "sidewalk_tiles", "shoulder", "storm_drain", "traffic_island", "median_strip"))
            ordered.add(BLOCKS.get(kind).asItem());
        // Include future registered blocks even if they have not received a preferred position yet.
        BLOCKS.values().forEach(block -> ordered.add(block.asItem()));
        return List.copyOf(ordered);
    }
    private static void register(String name, boolean directional) {
        var key = ResourceKey.create(Registries.BLOCK, id(name));
        var properties = BlockBehaviour.Properties.of().setId(key).mapColor(MapColor.STONE).strength(2.0f, 6.0f).sound(SoundType.STONE);
        Block block = name.startsWith("turn_arrow_") ? new GlazedTerracottaBlock(properties)
            : directional ? new RotatedPillarBlock(properties) : new Block(properties);
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        BLOCKS.put(name, block);
        var itemKey = ResourceKey.create(Registries.ITEM, id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
    }
    public static BlockState state(RoadPlanner.Cell cell, RoadSettings settings) {
        String shade = (cell.material() == null ? settings.material() : cell.material()).name().toLowerCase(Locale.ROOT);
        String name = switch (cell.surface()) {
            case ASPHALT -> "asphalt_" + shade;
            case WHITE -> "white_marking_" + shade;
            case YELLOW -> "yellow_marking_" + shade;
            case CURB -> "curb";
            case SIDEWALK -> "sidewalk_tiles";
            case SHOULDER -> "shoulder";
            case DRAIN -> "storm_drain";
            case CROSSWALK -> "crosswalk_" + shade;
            case STOP -> "stop_line_" + shade;
            case ARROW -> "turn_arrow_" + shade;
            case ISLAND -> "traffic_island";
            case MEDIAN -> "median_strip";
        };
        BlockState state = BLOCKS.get(name).defaultBlockState();
        if (state.hasProperty(RotatedPillarBlock.AXIS)) state = state.setValue(RotatedPillarBlock.AXIS, cell.alongX() ? Direction.Axis.X : Direction.Axis.Z);
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            Direction facing = switch (cell.heading()) { case 1 -> Direction.EAST; case 2 -> Direction.NORTH; case 3 -> Direction.WEST; default -> Direction.SOUTH; };
            state = state.setValue(HorizontalDirectionalBlock.FACING, facing);
        }
        return state;
    }
    public static boolean carriageway(BlockState state) {
        return BLOCKS.entrySet().stream().anyMatch(e -> e.getValue() == state.getBlock() &&
            (e.getKey().startsWith("asphalt_") || e.getKey().contains("marking_") || e.getKey().startsWith("crosswalk_")
             || e.getKey().startsWith("stop_line_") || e.getKey().startsWith("turn_arrow_") || e.getKey().equals("storm_drain")));
    }
    private RoadBlocks() {}
}
