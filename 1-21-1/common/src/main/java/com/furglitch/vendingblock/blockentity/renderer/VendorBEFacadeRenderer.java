package com.furglitch.vendingblock.blockentity.renderer;

import java.util.List;

import com.furglitch.vendingblock.block.VendorBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public class VendorBEFacadeRenderer {

    private static final int VERTEX_STRIDE = 8;
    private static final int UV_OFFSET = 4;

    private final RandomSource random = RandomSource.create();

    public void renderFacade(VendorBE entity, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState facade = entity.getFacadeState();
        Level level = entity.getLevel();
        if (facade == null || level == null) return;

        Minecraft mc = Minecraft.getInstance();
        BakedModel baseModel = mc.getBlockRenderer().getBlockModel(entity.getBlockState().setValue(VendorBlock.FACADE, false));
        BakedModel facadeModel = mc.getBlockRenderer().getBlockModel(facade);
        TextureAtlasSprite baseSprite = baseModel.getParticleIcon();

        boolean translucent = ItemBlockRenderTypes.getChunkRenderType(facade) == RenderType.translucent();
        VertexConsumer consumer = bufferSource.getBuffer(translucent ? RenderType.translucent() : RenderType.cutout());

        for (BakedQuad quad : baseModel.getQuads(null, null, random)) {
            if (quad.getSprite() != baseSprite) continue;

            List<BakedQuad> faces = facadeModel.getQuads(facade, quad.getDirection(), random);
            BakedQuad face = faces.isEmpty() ? null : faces.get(0);
            TextureAtlasSprite sprite = face != null ? face.getSprite() : facadeModel.getParticleIcon();
            int tint = face != null && face.isTinted()
                ? mc.getBlockColors().getColor(facade, level, entity.getBlockPos(), face.getTintIndex())
                : 0xFFFFFF;
            float shade = level.getShade(quad.getDirection(), quad.isShade());

            consumer.putBulkData(poseStack.last(), retexture(quad, sprite),
                ((tint >> 16) & 0xFF) / 255f * shade, ((tint >> 8) & 0xFF) / 255f * shade, (tint & 0xFF) / 255f * shade,
                1.0f, packedLight, packedOverlay);
        }
    }

    private static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite target) {
        TextureAtlasSprite from = quad.getSprite();
        int[] vertices = quad.getVertices().clone();
        for (int i = UV_OFFSET; i < vertices.length; i += VERTEX_STRIDE) {
            vertices[i]     = Float.floatToRawIntBits(target.getU(from.getUOffset(Float.intBitsToFloat(vertices[i]))));
            vertices[i + 1] = Float.floatToRawIntBits(target.getV(from.getVOffset(Float.intBitsToFloat(vertices[i + 1]))));
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), target, quad.isShade());
    }
}
