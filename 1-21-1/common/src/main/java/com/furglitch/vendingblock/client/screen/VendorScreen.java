package com.furglitch.vendingblock.client.screen;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.menu.VendorMenu;
import com.furglitch.vendingblock.network.VendorNetwork;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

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

    private static final int LIMIT_X = 179;
    private static final int LIMIT_Y = 50;

    private static final int TOGGLE_X = 179;
    private static final int TOGGLE_Y = 96;
    private static final int TOGGLE_SPACING = 20;

    private static final int OWNER_X = 179;
    private static final int OWNER_Y = 142;

    private boolean showAdmin = false;
    private EditBox ownerBox;

    public VendorScreen(VendorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth  = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        ownerBox = new EditBox(this.font, this.leftPos + OWNER_X, this.topPos + OWNER_Y, 74, 12, Component.translatable("gui.vendingblock.owner"));
        ownerBox.setMaxLength(16);
        ownerBox.setFilter(s -> s.matches("[A-Za-z0-9_]*"));
        ownerBox.setHint(Component.translatable("gui.vendingblock.owner").withStyle(ChatFormatting.DARK_GRAY));
        ownerBox.visible = showAdmin && canAdmin();
        addRenderableWidget(ownerBox);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = (this.width  - this.imageWidth)  / 2;
        int y = (this.height - this.imageHeight) / 2;

        // Main trade panel
        graphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight, 384, 256);

        // Price and product slot icons
        if (!this.menu.getSlot(9).hasItem()) {
            graphics.blit(TEXTURE, x + 116, y + 53, 16, 176, 16, 16, 384, 256);
        }
        if (!this.menu.getSlot(10).hasItem()) {
            graphics.blit(TEXTURE, x + 116, y + 17, 0, 176, 16, 16, 384, 256);
        }

        // Admin panel
        if (!showAdmin) {
            graphics.blit(TEXTURE, x + TAB_X, y + TAB_Y, 0, 224, TAB_W, TAB_H, 384, 256);
        } else if (showAdmin) {
            graphics.blit(TEXTURE, x + this.imageWidth, y + TAB_Y, TAB_X, 0, ADMIN_PANEL_W, ADMIN_PANEL_H, 384, 256);

            // Facade slot
            if (!this.menu.getSlot(11).hasItem()) {
                graphics.blit(TEXTURE, x + 179, y + 28, 32, 176, 16, 16, 384, 256);
            }
            graphics.drawString(this.font, Component.translatable("gui.vendingblock.facade"), x + 199, y + 32, 0x404040, false);

            // Trade limit
            int limit = this.menu.getTransactionLimit();
            Component limitText = limit == 0 ? Component.translatable("gui.vendingblock.limit.none") : Component.literal(String.valueOf(limit));
            graphics.drawString(this.font, Component.translatable("gui.vendingblock.limit"), x + LIMIT_X, y + LIMIT_Y, 0x404040, false);
            renderLimitButton(graphics, x + LIMIT_X, y + LIMIT_Y + 10, 16, isMouseOver(mouseX, mouseY, LIMIT_X, LIMIT_Y + 10, 16, 16));
            graphics.drawString(this.font, limitText, x + LIMIT_X + 30 - this.font.width(limitText) / 2, y + LIMIT_Y + 14, 0x404040, false);
            renderLimitButton(graphics, x + LIMIT_X + 44, y + LIMIT_Y + 10, 0, isMouseOver(mouseX, mouseY, LIMIT_X + 44, LIMIT_Y + 10, 16, 16));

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

        if (this.hoveredSlot != null && !this.hoveredSlot.hasItem() && this.menu.getCarried().isEmpty()) {
            if (this.hoveredSlot.index == 9) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.price.tooltip"), 160), mouseX, mouseY);
            } else if (this.hoveredSlot.index == 10) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.product.tooltip"), 160), mouseX, mouseY);
            } else if (this.hoveredSlot.index == 11) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.facade.tooltip"), 160), mouseX, mouseY);
            }
        }

        if (showAdmin && isMouseOver(mouseX, mouseY, LIMIT_X, LIMIT_Y + 10, 60, 16)) {
            graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.limit.tooltip"), 160), mouseX, mouseY);
        }

        if (showAdmin && canAdmin()) {
            if (isMouseOverToggle(mouseX, mouseY, 0)) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.infinite.tooltip"), 160), mouseX, mouseY);
            } else if (isMouseOverToggle(mouseX, mouseY, 1)) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.discard.tooltip"), 160), mouseX, mouseY);
            } else if (ownerBox.isMouseOver(mouseX, mouseY) && !ownerBox.isFocused()) {
                graphics.renderTooltip(this.font, this.font.split(Component.translatable("gui.vendingblock.owner.tooltip"), 160), mouseX, mouseY);
            }
        }
    }

    private void renderLimitButton(GuiGraphics graphics, int buttonX, int buttonY, int iconU, boolean hovered) {
        graphics.blit(TEXTURE, buttonX, buttonY, hovered ? 16 : 0, 208, 16, 16, 384, 256);
        graphics.blit(TEXTURE, buttonX, buttonY, iconU, 176, 16, 16, 384, 256);
    }

    private void renderToggle(GuiGraphics graphics, int x, int y, int index, boolean enabled, String label, int mouseX, int mouseY) {
        int toggleY = y + TOGGLE_Y + index * TOGGLE_SPACING;
        int u = (enabled ? 32 : 0) + (isMouseOverToggle(mouseX, mouseY, index) ? 16 : 0);
        graphics.blit(TEXTURE, x + TOGGLE_X, toggleY, u, 208, 16, 16, 384, 256);
        graphics.drawString(this.font, Component.translatable(label), x + TOGGLE_X + 20, toggleY + 4, 0x404040, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!ownerBox.isMouseOver(mouseX, mouseY)) {
            ownerBox.setFocused(false);
        }
        if (button == 0 && isMouseOverTab((int) mouseX, (int) mouseY)) {
            showAdmin = !showAdmin;
            this.menu.setAdminOpen(showAdmin);
            ownerBox.visible = showAdmin && canAdmin();
            ownerBox.setFocused(false);
            return true;
        }
        if (button == 0 && showAdmin) {
            int step = hasShiftDown() ? 2 : 0;
            if (isMouseOver((int) mouseX, (int) mouseY, LIMIT_X, LIMIT_Y + 10, 16, 16)) {
                clickButton(2 + step);
                return true;
            }
            if (isMouseOver((int) mouseX, (int) mouseY, LIMIT_X + 44, LIMIT_Y + 10, 16, 16)) {
                clickButton(3 + step);
                return true;
            }
        }
        if (button == 0 && showAdmin && canAdmin()) {
            for (int i = 0; i < 2; i++) {
                if (isMouseOverToggle((int) mouseX, (int) mouseY, i)) {
                    clickButton(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        // Price and product amount
        if (this.hoveredSlot != null && (this.hoveredSlot.index == 9 || this.hoveredSlot.index == 10) && this.hoveredSlot.hasItem() && scrollY != 0) {
            int id = (this.hoveredSlot.index == 9 ? 6 : 10) + (scrollY > 0 ? 1 : 0) + (hasShiftDown() ? 2 : 0);
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ownerBox.isFocused()) {
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                String name = ownerBox.getValue().trim();
                if (!name.isEmpty()) {
                    VendorNetwork.sendSetOwner(name);
                    ownerBox.setValue("");
                    ownerBox.setFocused(false);
                }
                return true;
            }
            if (keyCode != InputConstants.KEY_ESCAPE) {
                return ownerBox.keyPressed(keyCode, scanCode, modifiers) || ownerBox.canConsumeInput();
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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

    /** Screen areas outside the main panel, kept clear by recipe viewers. */
    public List<Rect2i> getExtraAreas() {
        return showAdmin
            ? List.of(new Rect2i(this.leftPos + this.imageWidth, this.topPos + TAB_Y, ADMIN_PANEL_W, ADMIN_PANEL_H))
            : List.of(new Rect2i(this.leftPos + TAB_X, this.topPos + TAB_Y, TAB_W, TAB_H));
    }

    public Rect2i getSlotArea(Slot slot) {
        return new Rect2i(this.leftPos + slot.x, this.topPos + slot.y, 16, 16);
    }

    private void clickButton(int id) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private boolean canAdmin() {
        return this.minecraft != null && this.minecraft.player != null && VendorMenu.isAdmin(this.minecraft.player);
    }

    private boolean isMouseOverToggle(int mouseX, int mouseY, int index) {
        return isMouseOver(mouseX, mouseY, TOGGLE_X, TOGGLE_Y + index * TOGGLE_SPACING, 16, 16);
    }

    private boolean isMouseOver(int mouseX, int mouseY, int relX, int relY, int w, int h) {
        int x = (this.width  - this.imageWidth)  / 2 + relX;
        int y = (this.height - this.imageHeight) / 2 + relY;
        return mouseX >= x && mouseX < x + w
            && mouseY >= y && mouseY < y + h;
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
