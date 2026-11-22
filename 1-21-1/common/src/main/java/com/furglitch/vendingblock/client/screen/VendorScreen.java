package com.furglitch.vendingblock.client.screen;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.menu.VendorMenu;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;

@Environment(EnvType.CLIENT)
public class VendorScreen extends AbstractContainerScreen<VendorMenu> {

    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "textures/gui/container/vendor.png");

    private static final int TAB_X = 176;
    private static final int TAB_Y = 7;
    private static final int TAB_W = 20;
    private static final int TAB_H = 22;

    private static final int ADMIN_PANEL_W = 83;
    private static final int ADMIN_PANEL_H = 152;

    private static final int TOGGLE_X = 179;
    private static final int TOGGLE_Y = 64;
    private static final int TOGGLE_SPACING = 20;

    private boolean showAdmin = false;

    public VendorScreen(VendorMenu menu, Inventory playerInventory, Component title) {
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

        // Main trade panel
        graphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight, 384, 256);

        // Admin panel
        if (!showAdmin) {
            graphics.blit(TEXTURE, x + TAB_X, y + TAB_Y, 0, 224, TAB_W, TAB_H, 384, 256);
        } else if (showAdmin) {
            graphics.blit(TEXTURE, x + this.imageWidth, y + TAB_Y, TAB_X, 0, ADMIN_PANEL_W, ADMIN_PANEL_H, 384, 256);

            // Facade slot icon
            if (!this.menu.getSlot(11).hasItem()) {
                graphics.blit(TEXTURE, x + 179, y + 28, 32, 176, 16, 16, 384, 256);
            }

            // Admin toggles
            if (canAdmin()) {
                graphics.drawString(this.font, Component.translatable("gui.vendingblock.admin"), x + TOGGLE_X, y + TOGGLE_Y - 12, 0x404040, false);
                renderToggle(graphics, x, y, 0, this.menu.isInfinite(), "gui.vendingblock.infinite", mouseX, mouseY);
                renderToggle(graphics, x, y, 1, this.menu.isDiscardPayment(), "gui.vendingblock.discard", mouseX, mouseY);
            }
        }

        // Tab icon (always visible)
        int iconU = isMouseOverTab(mouseX, mouseY) ? 16 : 0;
        graphics.blit(TEXTURE, x + TAB_X, y + TAB_Y + 3, iconU, 192, 16, 16, 384, 256);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        if (showAdmin && canAdmin()) {
            if (isMouseOverToggle(mouseX, mouseY, 0)) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.infinite.tooltip"), 160), mouseX, mouseY);
            } else if (isMouseOverToggle(mouseX, mouseY, 1)) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.discard.tooltip"), 160), mouseX, mouseY);
            }
        }
    }

    private void renderToggle(GuiGraphics graphics, int x, int y, int index, boolean enabled, String label, int mouseX, int mouseY) {
        int toggleY = y + TOGGLE_Y + index * TOGGLE_SPACING;
        int u = (enabled ? 32 : 0) + (isMouseOverToggle(mouseX, mouseY, index) ? 16 : 0);
        graphics.blit(TEXTURE, x + TOGGLE_X, toggleY, u, 208, 16, 16, 384, 256);
        graphics.drawString(this.font, Component.translatable(label), x + TOGGLE_X + 20, toggleY + 4, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isMouseOverTab((int) mouseX, (int) mouseY)) {
            showAdmin = !showAdmin;
            this.menu.setAdminOpen(showAdmin);
            return true;
        }
        if (button == 0 && showAdmin && canAdmin()) {
            for (int i = 0; i < 2; i++) {
                if (isMouseOverToggle((int) mouseX, (int) mouseY, i)) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i);
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int button) {
        int panelX = guiLeft + this.imageWidth;
        int panelY = guiTop + TAB_Y;
        boolean overPanel = showAdmin
            && mouseX >= panelX && mouseX < panelX + ADMIN_PANEL_W
            && mouseY >= panelY && mouseY < panelY + ADMIN_PANEL_H;
        return !overPanel && super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop, button);
    }

    private boolean canAdmin() {
        return this.minecraft != null && this.minecraft.player != null && this.minecraft.player.hasPermissions(2);
    }

    private boolean isMouseOverToggle(int mouseX, int mouseY, int index) {
        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;
        int toggleScreenX = x + TOGGLE_X;
        int toggleScreenY = y + TOGGLE_Y + index * TOGGLE_SPACING;
        return mouseX >= toggleScreenX && mouseX < toggleScreenX + 16
            && mouseY >= toggleScreenY && mouseY < toggleScreenY + 16;
    }

    private boolean isMouseOverTab(int mouseX, int mouseY) {
        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;
        int tabScreenX = x + TAB_X;
        int tabScreenY = y + TAB_Y;
        return mouseX >= tabScreenX && mouseX < tabScreenX + TAB_W
            && mouseY >= tabScreenY && mouseY < tabScreenY + TAB_H;
    }
}
