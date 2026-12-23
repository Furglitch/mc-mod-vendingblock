package com.furglitch.vendingblock.menu;

import org.jetbrains.annotations.Nullable;

import com.furglitch.vendingblock.blockentity.VendorBE;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A menu with ghost slots, which hold copies of items set by clicking or by dragging from a recipe viewer. */
public abstract class GhostMenu extends AbstractContainerMenu {

    protected GhostMenu(@Nullable MenuType<?> type, int syncId) {
        super(type, syncId);
    }

    public boolean canGhost(Slot slot, ItemStack stack) {
        return slot instanceof GhostSlot ghost && ghost.isActive() && !stack.isEmpty() && ghost.accepts(stack);
    }

    public void setGhost(int slotIndex, ItemStack stack, Player player) {
        if (slotIndex < 0 || slotIndex >= slots.size() || !(slots.get(slotIndex) instanceof GhostSlot ghost)) return;
        if (stack.isEmpty()) {
            ghost.set(ItemStack.EMPTY);
        } else if (ghost.accepts(stack)) {
            ghost.set(stack.copyWithCount(Math.min(stack.getCount(), ghost.getMaxStackSize(stack))));
        } else if (!player.level().isClientSide()) {
            player.sendSystemMessage(getRejection(slotIndex, stack));
        }
    }

    /** @return the message sent when a ghost slot refuses an item. */
    protected Component getRejection(int slotIndex, ItemStack stack) {
        return facadeRejection(stack);
    }

    protected static Component facadeRejection(ItemStack stack) {
        if (!VendorBE.isValidFacade(stack)) return Component.translatable("msg.vendingblock.blacklist.fullBlock", stack.getHoverName());
        return Component.translatable("msg.vendingblock.blacklist.facade", stack.getHoverName());
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        // Ghost slots copy the carried item instead of taking it. Right-click copies a single item.
        if (slotId >= 0 && slotId < slots.size() && slots.get(slotId) instanceof GhostSlot) {
            if (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE) {
                ItemStack carried = getCarried();
                setGhost(slotId, button == 1 && !carried.isEmpty() ? carried.copyWithCount(1) : carried, player);
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return !(slot instanceof GhostSlot);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(slot instanceof GhostSlot);
    }

    public static class GhostSlot extends Slot {

        public GhostSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        public boolean accepts(ItemStack stack) {
            return true;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }
}
