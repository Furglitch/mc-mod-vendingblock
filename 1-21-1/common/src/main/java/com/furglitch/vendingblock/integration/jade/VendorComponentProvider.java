package com.furglitch.vendingblock.integration.jade;

import java.util.List;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.client.hud.VendorHud;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElementHelper;

public enum VendorComponentProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "vendor");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (accessor.getBlockEntity() instanceof VendorBE vendor) appendLines(tooltip, VendorHud.getLines(vendor));
    }

    /** Adds HUD lines to a Jade tooltip, so both show the same information. */
    static void appendLines(ITooltip tooltip, List<VendorHud.Line> lines) {
        for (VendorHud.Line line : lines) {
            MutableComponent text = line.text().copy().withStyle(style -> style.withColor(line.color()));
            if (line.icon().isEmpty()) {
                tooltip.add(text);
            } else {
                tooltip.add(IElementHelper.get().smallItem(line.icon()));
                tooltip.append(text);
            }
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
