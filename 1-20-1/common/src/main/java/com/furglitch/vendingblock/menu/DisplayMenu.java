package com.furglitch.vendingblock.menu;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.registry.MenuRegistry;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class DisplayMenu extends GhostMenu {

    public static final int CONTAINER_SIZE = 2;

    private final Container container;

    // CLIENT
    public DisplayMenu(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(CONTAINER_SIZE));
    }

    // SERVER
    public DisplayMenu(int syncId, Inventory playerInventory, Container container) {
        super(MenuRegistry.DISPLAY_MENU.get(), syncId);
        this.container = container;
        checkContainerSize(container, CONTAINER_SIZE);

        // Displayed item
        addSlot(new Slot(container, 0, 62, 35) {
            @Override
            public int getMaxStackSize() { return 1; }
        });

        // Facade slot
        addSlot(new GhostSlot(container, 1, 98, 35) {
            @Override
            public boolean accepts(ItemStack stack) {
                return VendorBE.isValidFacade(stack) && !VendingBlock.getServerConfig().admin.isFacadeBlacklisted(stack);
            }

            @Override
            public int getMaxStackSize() { return 1; }
        });

        // Player inventory (27 slots)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        // Player hotbar (9 slots)
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack slotStack = slot.getItem();
        ItemStack returnStack = slotStack.copy();

        if (slotIndex == 0) {
            if (!moveItemStackTo(slotStack, CONTAINER_SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (slotIndex >= CONTAINER_SIZE) {
            if (!moveItemStackTo(slotStack, 0, 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (slotStack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, slotStack);
        return returnStack;
    }
}
