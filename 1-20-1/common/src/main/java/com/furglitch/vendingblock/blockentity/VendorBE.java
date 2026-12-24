package com.furglitch.vendingblock.blockentity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.block.VendorBlock;
import com.furglitch.vendingblock.menu.VendorMenu;
import com.furglitch.vendingblock.registry.BlockEntityRegistry;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;

public class VendorBE extends BaseContainerBlockEntity implements OwnedBlockEntity, WorldlyContainer {

    private static final int[] STOCK_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    public static final int SLOT_COUNT = 12;
    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private UUID ownerID;
    private String ownerName;
    private boolean infinite;
    private boolean discardPayment;
    private int transactionLimit;
    private final Map<UUID, Integer> transactions = new HashMap<>();

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> infinite ? 1 : 0;
                case 1 -> discardPayment ? 1 : 0;
                case 2 -> transactionLimit;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> infinite = value == 1;
                case 1 -> discardPayment = value == 1;
                case 2 -> transactionLimit = value;
            }
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public VendorBE(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.VENDOR_BE.get(), pos, state);
    }

    public void setOwner(Player player) {
        this.ownerID = player.getUUID();
        this.ownerName = player.getName().getString();
        setChanged();
    }

    public void setOwnerName(String name) {
        Player player = level != null && level.getServer() != null ? level.getServer().getPlayerList().getPlayerByName(name) : null;
        this.ownerID = player != null ? player.getUUID() : null;
        this.ownerName = name;
        setChanged();
    }

    public UUID getOwnerID() {
        return ownerID;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public boolean isOwner(Player player) {
        if (this.ownerID != null && this.ownerID.equals(player.getUUID())) {
            return true;
        }
        if (this.ownerName != null && this.ownerName.equals(player.getName().getString())) {
            this.ownerID = player.getUUID();
            setChanged();
            return true;
        }
        return false;
    }

    @Override
    public boolean canBreak(Player player) {
        return isOwner(player) || VendingBlock.getServerConfig().admin.getBreakLevel().allows(player);
    }

    public boolean isInfinite() {
        return infinite;
    }

    public boolean isDiscardPayment() {
        return discardPayment;
    }

    public int getTransactionLimit() {
        return transactionLimit;
    }

    public boolean hasReachedLimit(Player player) {
        return transactionLimit > 0 && transactions.getOrDefault(player.getUUID(), 0) >= transactionLimit;
    }

    public void addTransaction(Player player) {
        transactions.merge(player.getUUID(), 1, Integer::sum);
        setChanged();
    }

    /**
     * @return true if slot 10 (product slot) has an item that is not in any of slots 0-8 (stock slots).
     */
    public boolean isOutOfStock() {
        ItemStack product = getItem(10);
        if (product.isEmpty() || infinite) return false;

        for (int i = 0; i <= 8; i++) {
            ItemStack stock = getItem(i);
            if (!stock.isEmpty() && ItemStack.isSameItem(product, stock)) {
                return false;
            }
        }
        return true;
    }

    /**
     * @return the facade block, or null if the facade slot is empty or doesn't hold a valid block.
     */
    public BlockState getFacadeState() {
        ItemStack facade = getItem(11);
        return isValidFacade(facade) ? ((BlockItem) facade.getItem()).getBlock().defaultBlockState() : null;
    }

    /**
     * @return true if the stack is a block item for a full, model-rendered cube.
     */
    public static boolean isValidFacade(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) return false;
        BlockState state = blockItem.getBlock().defaultBlockState();
        return state.getRenderShape() == RenderShape.MODEL && state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.vendingblock.vending_block");
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(items, slot, count);
        if (!result.isEmpty()) setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    // Automation can restock the stock slots, but never take items out
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < 9;
    }

    @Override
    public boolean canTakeItem(Container target, int slot, ItemStack stack) {
        return false;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return STOCK_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide()) {
            boolean hasFacade = getFacadeState() != null;
            if (getBlockState().getValue(VendorBlock.FACADE) != hasFacade) {
                level.setBlock(getBlockPos(), getBlockState().setValue(VendorBlock.FACADE, hasFacade), 3);
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected AbstractContainerMenu createMenu(int syncId, Inventory playerInventory) {
        return new VendorMenu(syncId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        if (this.ownerID != null) tag.putUUID("ownerID", this.ownerID);
        if (this.ownerName != null) tag.putString("ownerName", this.ownerName);
        tag.putBoolean("infinite", this.infinite);
        tag.putBoolean("discardPayment", this.discardPayment);
        tag.putInt("transactionLimit", this.transactionLimit);
        ListTag transactionList = new ListTag();
        transactions.forEach((id, count) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", id);
            entry.putInt("count", count);
            transactionList.add(entry);
        });
        tag.put("transactions", transactionList);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        if (tag.hasUUID("ownerID")) this.ownerID = tag.getUUID("ownerID");
        if (tag.contains("ownerName")) this.ownerName = tag.getString("ownerName");
        this.infinite = tag.getBoolean("infinite");
        this.discardPayment = tag.getBoolean("discardPayment");
        this.transactionLimit = tag.getInt("transactionLimit");
        if (tag.contains("transactions")) {
            transactions.clear();
            for (Tag entry : tag.getList("transactions", Tag.TAG_COMPOUND)) {
                CompoundTag compound = (CompoundTag) entry;
                transactions.put(compound.getUUID("id"), compound.getInt("count"));
            }
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        tag.remove("transactions");
        return tag;
    }

    public static class Ticker<T extends VendorBE> implements BlockEntityTicker<T> {
        @Override
        public void tick(Level level, BlockPos pos, BlockState state, T blockEntity) {
            // VendingBlock.LOGGER.info("VendorBE Tick");
        }
    }

}
