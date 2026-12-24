package com.furglitch.vendingblock.client.hud;

import java.util.ArrayList;
import java.util.List;

import com.furglitch.vendingblock.blockentity.DisplayBE;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.blockentity.transaction.VendorBETransaction;

import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.platform.Platform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class VendorHud {

    private static final int COLOR_TEXT  = 0xFFFFFF;
    private static final int COLOR_LABEL = 0xAAAAAA;
    private static final int COLOR_ERROR = 0xFF5555;

    public record Line(Component text, ItemStack icon, int color) {
        int height() { return icon.isEmpty() ? 10 : 18; }
    }

    public static void init() {
        if (Platform.isModLoaded("jade")) return;
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> render(graphics));
    }

    private static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.options.hideGui || mc.screen != null) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        List<Line> lines;
        BlockEntity blockEntity = mc.level.getBlockEntity(hit.getBlockPos());
        if (blockEntity instanceof VendorBE vendor) {
            lines = getLines(vendor);
        } else if (blockEntity instanceof DisplayBE display) {
            lines = getLines(display);
        } else {
            return;
        }

        int width = 0, height = 0;
        for (Line line : lines) {
            width = Math.max(width, lineWidth(mc, line));
            height += line.height();
        }

        int x = graphics.guiWidth() / 2 + 32;
        int y = Math.max(4, (graphics.guiHeight() - height) / 2);
        TooltipRenderUtil.renderTooltipBackground(graphics, x, y, width, height, 0);

        for (Line line : lines) {
            int lineX = x + (width - lineWidth(mc, line)) / 2;
            if (line.icon().isEmpty()) {
                graphics.drawString(mc.font, line.text(), lineX, y + 1, line.color());
            } else {
                graphics.renderItem(line.icon(), lineX, y + 1);
                graphics.drawString(mc.font, line.text(), lineX + 18, y + 5, line.color());
            }
            y += line.height();
        }
    }

    public static List<Line> getLines(VendorBE vendor) {
        List<Line> lines = new ArrayList<>();
        ItemStack product = vendor.getItem(10);
        ItemStack price = vendor.getItem(9);

        // Owner
        Component owner = vendor.getOwnerName() != null
            ? Component.translatable("hint.vendingblock.owner", vendor.getOwnerName())
            : Component.translatable("hint.vendingblock.owner.none");
        lines.add(text(owner, COLOR_TEXT));

        if (product.isEmpty() && price.isEmpty()) {
            lines.add(text(Component.translatable("hint.vendingblock.error.setup"), COLOR_ERROR));
            return lines;
        }

        // Product and price
        if (!product.isEmpty()) {
            lines.add(text(Component.translatable(price.isEmpty() ? "hint.vendingblock.giveaway" : "hint.vendingblock.sell"), COLOR_LABEL));
            lines.add(item(product));
        }
        if (!price.isEmpty()) {
            lines.add(text(Component.translatable(product.isEmpty() ? "hint.vendingblock.request" : "hint.vendingblock.price"), COLOR_LABEL));
            lines.add(item(price));
        }

        // Errors
        if (!VendorBETransaction.checkStock(vendor, product)) {
            lines.add(text(Component.translatable("hint.vendingblock.error.sold"), COLOR_ERROR));
        } else if (!VendorBETransaction.checkStockSpace(vendor, product, price)) {
            lines.add(text(Component.translatable("hint.vendingblock.error.full"), COLOR_ERROR));
        }

        // Trade limit
        if (vendor.getTransactionLimit() > 0) {
            lines.add(text(Component.translatable("hint.vendingblock.limit", vendor.getTransactionLimit()), COLOR_LABEL));
        }
        return lines;
    }

    public static List<Line> getLines(DisplayBE display) {
        List<Line> lines = new ArrayList<>();
        Component owner = display.getOwnerName() != null
            ? Component.translatable("hint.vendingblock.display.owner", display.getOwnerName())
            : Component.translatable("hint.vendingblock.display.owner.none");
        lines.add(text(owner, COLOR_TEXT));

        if (display.getItem().isEmpty()) {
            lines.add(text(Component.translatable("hint.vendingblock.display.empty"), COLOR_LABEL));
        } else {
            lines.add(item(display.getItem()));
        }
        return lines;
    }

    private static Line text(Component text, int color) {
        return new Line(text, ItemStack.EMPTY, color);
    }

    private static Line item(ItemStack stack) {
        Component name = stack.getCount() > 1
            ? stack.getHoverName().copy().append(" x" + stack.getCount())
            : stack.getHoverName();
        return new Line(name, stack, COLOR_TEXT);
    }

    private static int lineWidth(Minecraft mc, Line line) {
        return mc.font.width(line.text()) + (line.icon().isEmpty() ? 0 : 18);
    }
}
