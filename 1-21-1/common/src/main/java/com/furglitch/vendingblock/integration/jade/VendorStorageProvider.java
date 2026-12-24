package com.furglitch.vendingblock.integration.jade;

import java.util.List;

import com.furglitch.vendingblock.VendingBlock;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.Accessor;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ViewGroup;

/** Hides Jade's inventory list for vendors. Returning an empty list stops Jade's default container view. */
public enum VendorStorageProvider implements IServerExtensionProvider<ItemStack> {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "vendor_storage");

    @Override
    public List<ViewGroup<ItemStack>> getGroups(Accessor<?> accessor) {
        return List.of();
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
