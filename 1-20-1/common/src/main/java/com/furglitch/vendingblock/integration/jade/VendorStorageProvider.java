package com.furglitch.vendingblock.integration.jade;

import java.util.List;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ViewGroup;

/** Hides Jade's inventory list for vendors. Returning an empty list stops Jade's default container view. */
public enum VendorStorageProvider implements IServerExtensionProvider<VendorBE, ItemStack> {
    INSTANCE;

    private static final ResourceLocation UID = new ResourceLocation(VendingBlock.MOD_ID, "vendor_storage");

    @Override
    public List<ViewGroup<ItemStack>> getGroups(ServerPlayer player, ServerLevel level, VendorBE vendor, boolean showDetails) {
        return List.of();
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
