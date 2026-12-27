package cz.dejvax.roadbuilder;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import cz.dejvax.roadbuilder.manual.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

public final class RoadBuilder implements ModInitializer {
    public static final String ID = "dejvax_road_builder";
    @Override public void onInitialize() {
        RoadBlocks.initialize();
        BlueprintPackets.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {RoadCommands.register(dispatcher);ManualCommands.register(dispatcher,registry);});
        ServerTickEvents.END_SERVER_TICK.register(RoadEditor::tick);
        ServerTickEvents.END_SERVER_TICK.register(ManualConstruction::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(ManualConstruction::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {RoadEditor.reset();ManualConstruction.reset();});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->ManualConstruction.sync(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->ManualConstruction.disconnected(handler.player.getUUID()));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!player.getItemInHand(hand).is(RoadBlocks.TOOL)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer serverPlayer) {
                try {
                    if (player.isShiftKeyDown()) { RoadEditor.requirePlanner(serverPlayer); RoadCommands.panel(serverPlayer); }
                    else RoadEditor.addPoint(serverPlayer, hit.getBlockPos());
                } catch (IllegalArgumentException e) { RoadEditor.message(serverPlayer, e.getMessage()); }
            }
            return InteractionResult.SUCCESS;
        });
    }
}
