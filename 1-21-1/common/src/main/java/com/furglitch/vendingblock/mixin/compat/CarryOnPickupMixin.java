package com.furglitch.vendingblock.mixin.compat;

import java.util.function.BiFunction;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.furglitch.vendingblock.blockentity.OwnedBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Stops Carry On players picking up vendors and displays they aren't allowed to break. Skipped when Carry On isn't installed. */
@Pseudo
@Mixin(targets = "tschipp.carryon.common.carry.PickupHandler", remap = false)
public class CarryOnPickupMixin {

    @Inject(method = "tryPickUpBlock", at = @At("HEAD"), cancellable = true, require = 0)
    private static void vendingblock$protectOwned(ServerPlayer player, BlockPos pos, Level level, BiFunction<BlockState, BlockPos, Boolean> pickupCallback, CallbackInfoReturnable<Boolean> cir) {
        if (level.getBlockEntity(pos) instanceof OwnedBlockEntity owned && !owned.canBreak(player)) {
            cir.setReturnValue(false);
        }
    }
}
