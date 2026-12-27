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
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import java.util.*;

public final class RoadBlocks {
    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static Item TOOL;
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(RoadBuilder.ID, path); }
    public static void initialize() {
        for (String shade : List.of("dark", "standard", "light")) {
            register("asphalt_" + shade, false);
            register("white_marking_" + shade, true);
            register("yellow_marking_" + shade, true);
        }
        for (String name : List.of("curb", "sidewalk_tiles", "shoulder", "storm_drain")) register(name, false);
        var toolKey = ResourceKey.create(Registries.ITEM, id("road_editor"));
        TOOL = Registry.register(BuiltInRegistries.ITEM, toolKey, new Item(new Item.Properties().setId(toolKey).stacksTo(1)));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(TOOL));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> BLOCKS.values().forEach(entries::accept));
    }
    private static void register(String name, boolean directional) {
        var key = ResourceKey.create(Registries.BLOCK, id(name));
        var properties = BlockBehaviour.Properties.of().setId(key).mapColor(MapColor.STONE).strength(2.0f, 6.0f).sound(SoundType.STONE);
        Block block = directional ? new RotatedPillarBlock(properties) : new Block(properties);
        Registry.register(BuiltInRegistries.BLOCK, key, block);
        BLOCKS.put(name, block);
        var itemKey = ResourceKey.create(Registries.ITEM, id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
    }
    public static BlockState state(RoadPlanner.Cell cell, RoadSettings settings) {
        String shade = settings.material().name().toLowerCase(Locale.ROOT);
        String name = switch (cell.surface()) {
            case ASPHALT -> "asphalt_" + shade;
            case WHITE -> "white_marking_" + shade;
            case YELLOW -> "yellow_marking_" + shade;
            case CURB -> "curb";
            case SIDEWALK -> "sidewalk_tiles";
            case SHOULDER -> "shoulder";
            case DRAIN -> "storm_drain";
        };
        BlockState state = BLOCKS.get(name).defaultBlockState();
        if (state.hasProperty(RotatedPillarBlock.AXIS)) state = state.setValue(RotatedPillarBlock.AXIS, cell.alongX() ? Direction.Axis.X : Direction.Axis.Z);
        return state;
    }
    private RoadBlocks() {}
}
