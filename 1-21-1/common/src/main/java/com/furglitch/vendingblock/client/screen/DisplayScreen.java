package com.furglitch.vendingblock.client.screen;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.menu.DisplayMenu;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

@Environment(EnvType.CLIENT)
public class DisplayScreen extends AbstractContainerScreen<DisplayMenu> {

    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "textures/gui/container/display.png");

    public DisplayScreen(DisplayMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth  = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;

        graphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Facade slot icon
        if (!this.menu.getSlot(1).hasItem()) {
            graphics.blit(TEXTURE, x + 98, y + 35, 0, 176, 16, 16);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (this.hoveredSlot != null && !this.hoveredSlot.hasItem() && this.menu.getCarried().isEmpty()) {
            if (this.hoveredSlot.index == 0) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.display.tooltip"), 160), mouseX, mouseY);
            } else if (this.hoveredSlot.index == 1) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.display.facade.tooltip"), 160), mouseX, mouseY);
            }
        }
    }

    public Rect2i getSlotArea(Slot slot) {
        return new Rect2i(this.leftPos + slot.x, this.topPos + slot.y, 16, 16);
    }
}
