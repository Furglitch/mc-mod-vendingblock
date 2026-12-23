package com.furglitch.vendingblock.menu;

import org.jetbrains.annotations.Nullable;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.registry.ItemRegistry;
import com.furglitch.vendingblock.registry.MenuRegistry;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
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
        addSlot(new GhostSlot(container, 9, 116, 53));

        // Product slot
        addSlot(new GhostSlot(container, 10, 116, 17) {
            @Override
            public boolean accepts(ItemStack stack) { return !VendingBlock.getServerConfig().admin.isProductBlacklisted(stack); }
        });

        // Facade slot
        addSlot(new GhostSlot(container, 11, 179, 28) {
            @Override
            public boolean accepts(ItemStack stack) {
                return VendorBE.isValidFacade(stack) && !VendingBlock.getServerConfig().admin.isFacadeBlacklisted(stack);
            }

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

    /** @return true if the player is holding the Vendor's Key, which unlocks admin settings. */
    public static boolean isAdmin(Player player) {
        return player.getMainHandItem().is(ItemRegistry.VENDOR_KEY.get());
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

    private static Component getRejection(int slotIndex, ItemStack stack) {
        if (slotIndex == 10) return Component.translatable("msg.vendingblock.blacklist.product", stack.getHoverName());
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

    @Override
    public boolean clickMenuButton(Player player, int id) {
        // Admin toggles
        if (id == 0 || id == 1) {
            if (!isAdmin(player)) return false;
            data.set(id, data.get(id) == 1 ? 0 : 1);
            return true;
        }

        // Trade limit: 2 = -1, 3 = +1, 4 = -10, 5 = +10
        if (id >= 2 && id <= 5) {
            if (blockEntity == null || !(blockEntity.isOwner(player) || isAdmin(player))) return false;
            data.set(2, Mth.clamp(data.get(2) + step(id - 2), 0, 999));
            return true;
        }

        // Price amount: 6 = -1, 7 = +1, 8 = -10, 9 = +10
        // Product amount: 10 = -1, 11 = +1, 12 = -10, 13 = +10
        if (id >= 6 && id <= 13) {
            int slot = id < 10 ? 9 : 10;
            ItemStack stack = container.getItem(slot);
            if (stack.isEmpty()) return false;
            container.setItem(slot, stack.copyWithCount(Mth.clamp(stack.getCount() + step((id - 6) % 4), 1, stack.getMaxStackSize())));
            return true;
        }
        return false;
    }

    private static int step(int offset) {
        return switch (offset) {
            case 0 -> -1;
            case 1 -> 1;
            case 2 -> -10;
            default -> 10;
        };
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
                if (!moveItemStackTo(slotStack, 0, 9, false)) {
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

    /** A slot holding a copy of an item, set by clicking or by dragging from a recipe viewer. */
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
