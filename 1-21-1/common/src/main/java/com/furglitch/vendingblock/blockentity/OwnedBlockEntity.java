package com.furglitch.vendingblock.blockentity;

import dev.architectury.event.EventResult;
import dev.architectury.utils.value.IntValue;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A block entity with an owner, protected from being broken by other players. */
public interface OwnedBlockEntity {

    boolean canBreak(Player player);

    static EventResult onBreak(Level level, BlockPos pos, BlockState state, ServerPlayer player, IntValue xp) {
        if (level.getBlockEntity(pos) instanceof OwnedBlockEntity owned && !owned.canBreak(player)) {
            player.displayClientMessage(Component.translatable("msg.vendingblock.break"), true);
            return EventResult.interruptFalse();
        }
        return EventResult.pass();
    }
}
