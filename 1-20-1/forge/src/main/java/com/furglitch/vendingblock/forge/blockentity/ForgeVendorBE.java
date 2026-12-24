package com.furglitch.vendingblock.forge.blockentity;

import com.furglitch.vendingblock.blockentity.VendorBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

public class ForgeVendorBE extends VendorBE {

    public ForgeVendorBE(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    // Forge's default handler ignores the vendor's side rules, which would let hoppers and pipes take its stock
    @Override
    protected IItemHandler createUnSidedHandler() {
        return new SidedInvWrapper(this, null);
    }
}
