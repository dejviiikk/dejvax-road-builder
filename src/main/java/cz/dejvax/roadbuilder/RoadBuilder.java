package cz.dejvax.roadbuilder;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;

public final class RoadBuilder implements ModInitializer {
    public static final String ID = "dejvax_road_builder";
    @Override public void onInitialize() {
        RoadBlocks.initialize();
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> RoadCommands.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(RoadEditor::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> RoadEditor.reset());
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!player.getItemInHand(hand).is(RoadBlocks.TOOL)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer serverPlayer) {
                try {
                    if (player.isShiftKeyDown()) { RoadEditor.requireBuilder(serverPlayer); RoadCommands.panel(serverPlayer); }
                    else RoadEditor.addPoint(serverPlayer, hit.getBlockPos());
                } catch (IllegalArgumentException e) { RoadEditor.message(serverPlayer, e.getMessage()); }
            }
            return InteractionResult.SUCCESS;
        });
    }
}
