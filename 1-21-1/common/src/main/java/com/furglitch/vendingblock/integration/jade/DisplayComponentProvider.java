package com.furglitch.vendingblock.integration.jade;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.DisplayBE;
import com.furglitch.vendingblock.client.hud.VendorHud;

import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum DisplayComponentProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "display");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (accessor.getBlockEntity() instanceof DisplayBE display) VendorComponentProvider.appendLines(tooltip, VendorHud.getLines(display));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
