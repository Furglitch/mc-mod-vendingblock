package com.furglitch.vendingblock.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.registry.BlockEntityRegistry;
import com.furglitch.vendingblock.fabric.blockentity.BlockEntityTypes;

public final class VendingBlockFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        VendingBlock.init();
        BlockEntityTypes.initBlockEntityTypes();

        // Always use the vendor's side rules, even when a mod asks without a side, so automation can't take its stock
        ItemStorage.SIDED.registerForBlockEntity((vendor, side) -> InventoryStorage.of((VendorBE) vendor, side == null ? Direction.UP : side),
            BlockEntityRegistry.VENDOR_BE.get());
    }
}
