package com.furglitch.vendingblock.menu;

import org.jetbrains.annotations.Nullable;

import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.registry.MenuRegistry;

import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class VendorMenu extends AbstractContainerMenu {

    private final Container container;
    private final ContainerData data;
    @Nullable public final VendorBE blockEntity;

    public static final int VENDOR_SLOTS   = 9;
    public static final int PRICE_SLOT     = 1;
    public static final int PRODUCT_SLOT   = 1;
    public static final int FACADE_SLOT    = 1;
    public static final int CONTAINER_SIZE = VENDOR_SLOTS + PRICE_SLOT + PRODUCT_SLOT + FACADE_SLOT;

    private boolean adminOpen = false;

    // CLIENT
    public VendorMenu(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(CONTAINER_SIZE), new SimpleContainerData(3));
    }

    // SERVER
    public VendorMenu(int syncId, Inventory playerInventory, VendorBE blockEntity) {
        this(syncId, playerInventory, blockEntity, blockEntity.data);
    }

    private VendorMenu(int syncId, Inventory playerInventory, Container container, ContainerData data) {
        super(MenuRegistry.VENDOR_MENU.get(), syncId);
        this.container = container;
        this.data = data;
        this.blockEntity = container instanceof VendorBE be ? be : null;
        checkContainerSize(container, CONTAINER_SIZE);
        checkContainerDataCount(data, 3);
        addDataSlots(data);

        // Vendor stock slots (3x3)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(container, row * 3 + col, 44 + col * 18, 17 + row * 18));
            }
        }

        // Price slot
        addSlot(new Slot(container, 9, 116, 17));

        // Product slot
        addSlot(new Slot(container, 10, 116, 53));

        // Facade slot
        addSlot(new Slot(container, 11, 179, 28) {
            @Override
            public boolean mayPlace(ItemStack stack) { return VendorBE.isValidFacade(stack); }

            @Override
            public int getMaxStackSize() { return 1; }

            @Override
            public boolean isActive() { return adminOpen; }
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

    public void setAdminOpen(boolean open) {
        this.adminOpen = open;
    }

    public boolean isInfinite() {
        return data.get(0) == 1;
    }

    public boolean isDiscardPayment() {
        return data.get(1) == 1;
    }

    public int getTransactionLimit() {
        return data.get(2);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        // Admin toggles
        if (id == 0 || id == 1) {
            if (!player.hasPermissions(2)) return false;
            data.set(id, data.get(id) == 1 ? 0 : 1);
            return true;
        }

        // Trade limit: 2 = -1, 3 = +1, 4 = -10, 5 = +10
        if (id >= 2 && id <= 5) {
            if (blockEntity == null || !blockEntity.isOwner(player)) return false;
            int step = switch (id) {
                case 2 -> -1;
                case 3 -> 1;
                case 4 -> -10;
                default -> 10;
            };
            data.set(2, Mth.clamp(data.get(2) + step, 0, 999));
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        ItemStack returnStack = ItemStack.EMPTY;
        final Slot slot = this.slots.get(slotIndex);
        if (slot.hasItem()) {
            final ItemStack slotStack = slot.getItem();
            returnStack = slotStack.copy();

            final int playerInventoryEnd = CONTAINER_SIZE + 27;
            final int playerHotbarEnd    = playerInventoryEnd + 9;

            if (slotIndex < CONTAINER_SIZE) {
                if (!moveItemStackTo(slotStack, CONTAINER_SIZE, playerHotbarEnd, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (slotIndex < playerInventoryEnd) {
                if (!moveItemStackTo(slotStack, 0, CONTAINER_SIZE - FACADE_SLOT, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (slotIndex < playerHotbarEnd) {
                if (!moveItemStackTo(slotStack, CONTAINER_SIZE, playerInventoryEnd, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }

            if (slotStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (slotStack.getCount() == returnStack.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, slotStack);
        }
        return returnStack;
    }
}
