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
        cz.dejvax.roadbuilder.automatic.AutomaticService.initialize();
        cz.dejvax.roadbuilder.automatic.AutomaticPackets.register();
        ServerTickEvents.END_SERVER_TICK.register(cz.dejvax.roadbuilder.automatic.AutomaticService::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(cz.dejvax.roadbuilder.automatic.AutomaticService::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> cz.dejvax.roadbuilder.automatic.AutomaticService.reset());
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->cz.dejvax.roadbuilder.automatic.AutomaticService.disconnected(handler.player.getUUID()));
        BlueprintPackets.register();
        cz.dejvax.roadbuilder.studio.StudioPackets.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {RoadCommands.register(dispatcher);ManualCommands.register(dispatcher,registry);});
        ServerTickEvents.END_SERVER_TICK.register(ManualConstruction::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(ManualConstruction::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {RoadEditor.reset();ManualConstruction.reset();cz.dejvax.roadbuilder.studio.StudioService.reset();});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->ManualConstruction.sync(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{ManualConstruction.disconnected(handler.player.getUUID());cz.dejvax.roadbuilder.studio.StudioService.disconnected(handler.player.getUUID());});
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.getItemInHand(hand).is(RoadBlocks.AUTOMATIC_TOOL)) {
                if (player instanceof ServerPlayer p) cz.dejvax.roadbuilder.automatic.AutomaticService.open(p);
                return InteractionResult.SUCCESS;
            }
            if (!player.getItemInHand(hand).is(RoadBlocks.TOOL)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer serverPlayer) {
                try {
                    cz.dejvax.roadbuilder.studio.StudioService.click(serverPlayer,hit.getBlockPos());
                } catch (IllegalArgumentException e) { RoadEditor.message(serverPlayer, e.getMessage()); }
            }
            return InteractionResult.SUCCESS;
        });
    }
}
