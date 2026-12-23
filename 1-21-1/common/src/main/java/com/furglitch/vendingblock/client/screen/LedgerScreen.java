package com.furglitch.vendingblock.client.screen;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import com.furglitch.vendingblock.ledger.LedgerData;
import com.furglitch.vendingblock.ledger.LedgerEntry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public class LedgerScreen extends Screen {

    private static final int BOOK_W = 192;
    private static final int TEXT_X = 36;
    private static final int TEXT_Y = 32;
    private static final int TEXT_W = 114;
    private static final int ENTRY_H = 31;
    private static final int PER_PAGE = 4;

    private static final int TEXT_COLOR = 0x000000;
    private static final int FADED_COLOR = 0x6B5A45;
    private static final int NEW_COLOR = 0xB06A00;

    private static final SimpleDateFormat FULL = new SimpleDateFormat("MMM d, yyyy HH:mm");

    private final List<LedgerEntry> entries;
    private final long lastRead;
    private int page = 0;
    private PageButton forward;
    private PageButton back;
    private ItemStack hoveredItem = ItemStack.EMPTY;

    public LedgerScreen(List<LedgerEntry> entries, long lastRead) {
        super(Component.translatable("item.vendingblock.ledger"));
        this.entries = new ArrayList<>(entries);
        Collections.reverse(this.entries);
        this.lastRead = lastRead;
    }

    public static void open(CompoundTag tag) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        List<LedgerEntry> entries = LedgerData.loadEntries(tag.getList("entries", Tag.TAG_COMPOUND), mc.level.registryAccess());
        mc.setScreen(new LedgerScreen(entries, tag.getLong("lastRead")));
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).bounds(this.width / 2 - 100, 196, 200, 20).build());
        int x = left();
        forward = addRenderableWidget(new PageButton(x + 116, 159, true, button -> turn(1), true));
        back = addRenderableWidget(new PageButton(x + 43, 159, false, button -> turn(-1), true));
        updateButtons();
    }

    private void turn(int direction) {
        page = Math.max(0, Math.min(pageCount() - 1, page + direction));
        updateButtons();
    }

    private void updateButtons() {
        forward.visible = page < pageCount() - 1;
        back.visible = page > 0;
    }

    private int pageCount() {
        return Math.max(1, (entries.size() + PER_PAGE - 1) / PER_PAGE);
    }

    private int left() {
        return (this.width - BOOK_W) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(BookViewScreen.BOOK_LOCATION, left(), 2, 0, 0, BOOK_W, BOOK_W);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int x = left() + TEXT_X;

        Component indicator = Component.translatable("book.pageIndicator", page + 1, pageCount());
        graphics.drawString(this.font, indicator, x + TEXT_W - this.font.width(indicator), 16, TEXT_COLOR, false);

        if (entries.isEmpty()) {
            Component empty = Component.translatable("gui.vendingblock.ledger.empty");
            graphics.drawString(this.font, empty, x + (TEXT_W - this.font.width(empty)) / 2, TEXT_Y + 50, FADED_COLOR, false);
            return;
        }

        hoveredItem = ItemStack.EMPTY;
        LedgerEntry hoveredEntry = null;
        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= entries.size()) break;
            LedgerEntry entry = entries.get(index);
            int y = TEXT_Y + i * ENTRY_H;

            if (i > 0) graphics.fill(x, y - 4, x + TEXT_W, y - 3, 0x30000000);

            // Buyer
            boolean unread = entry.time() > lastRead;
            String buyer = this.font.plainSubstrByWidth((unread ? "\u2605 " : "") + entry.buyer(), TEXT_W);
            graphics.drawString(this.font, buyer, x, y, unread ? NEW_COLOR : TEXT_COLOR, false);

            // Items
            int itemY = y + 10;
            int cursor = x;
            switch (entry.kind()) {
                case GIVEAWAY -> {
                    cursor = drawItem(graphics, entry.product(), cursor, itemY, mouseX, mouseY);
                    drawWord(graphics, "gui.vendingblock.ledger.free", cursor, itemY);
                }
                case DONATION -> {
                    cursor = drawWord(graphics, "gui.vendingblock.ledger.donated", x, itemY);
                    drawItem(graphics, entry.price(), cursor, itemY, mouseX, mouseY);
                }
                default -> {
                    cursor = drawItem(graphics, entry.product(), cursor, itemY, mouseX, mouseY);
                    cursor = drawWord(graphics, "gui.vendingblock.ledger.for", cursor, itemY);
                    drawItem(graphics, entry.price(), cursor, itemY, mouseX, mouseY);
                }
            }

            if (mouseX >= x && mouseX < x + TEXT_W && mouseY >= y && mouseY < y + ENTRY_H - 4) hoveredEntry = entry;
        }

        if (!hoveredItem.isEmpty()) {
            graphics.renderTooltip(this.font, hoveredItem, mouseX, mouseY);
        } else if (hoveredEntry != null) {
            graphics.renderComponentTooltip(this.font, List.of(
                Component.literal(hoveredEntry.buyer()),
                Component.literal(FULL.format(new Date(hoveredEntry.time()))),
                Component.literal(hoveredEntry.pos().toShortString() + " (" + dimensionName(hoveredEntry.dimension()) + ")")
            ), mouseX, mouseY);
        }
    }

    private int drawItem(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(this.font, stack, x, y);
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) hoveredItem = stack;
        return x + 20;
    }

    private int drawWord(GuiGraphics graphics, String key, int x, int y) {
        Component word = Component.translatable(key);
        graphics.drawString(this.font, word, x, y + 5, FADED_COLOR, false);
        return x + this.font.width(word) + 4;
    }

    private static String dimensionName(String dimension) {
        return dimension.substring(dimension.indexOf(':') + 1);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        turn(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
