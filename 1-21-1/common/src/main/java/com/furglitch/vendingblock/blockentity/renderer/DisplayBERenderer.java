package com.furglitch.vendingblock.blockentity.renderer;

import com.furglitch.vendingblock.block.DisplayBlock;
import com.furglitch.vendingblock.blockentity.DisplayBE;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class DisplayBERenderer implements BlockEntityRenderer<DisplayBE> {

    private final VendorBEProductRenderer itemRenderer = new VendorBEProductRenderer();
    private final VendorBEFacadeRenderer facadeRenderer = new VendorBEFacadeRenderer();

    public DisplayBERenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(DisplayBE entity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        facadeRenderer.renderFacade(entity, entity.getBlockState().setValue(DisplayBlock.FACADE, false), entity.getFacadeState(), poseStack, bufferSource, packedLight, packedOverlay);
        itemRenderer.renderItem(entity.getItem(), poseStack, bufferSource, entity.getLevel(), entity.getBlockPos());
    }
}
