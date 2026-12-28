package cz.dejvax.roadbuilder.automatic;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;

public final class AutomaticTool extends Item {
    public AutomaticTool(Properties properties){super(properties);}
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(player instanceof ServerPlayer p)AutomaticService.open(p);
        return InteractionResult.SUCCESS;
    }
}
