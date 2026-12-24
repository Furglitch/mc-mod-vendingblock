package com.furglitch.vendingblock.blockentity;

import java.util.UUID;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.block.DisplayBlock;
import com.furglitch.vendingblock.menu.DisplayMenu;
import com.furglitch.vendingblock.menu.VendorMenu;
import com.furglitch.vendingblock.registry.BlockEntityRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;

public class DisplayBE extends BlockEntity implements OwnedBlockEntity, MenuProvider {

    // Slot 0 is the displayed item, slot 1 is the facade (a ghost copy)
    public final SimpleContainer inventory = new SimpleContainer(DisplayMenu.CONTAINER_SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            onInventoryChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(DisplayBE.this, player);
        }
    };
    private UUID ownerID;
    private String ownerName;

    public DisplayBE(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.DISPLAY_BE.get(), pos, state);
    }

    public void setOwner(Player player) {
        this.ownerID = player.getUUID();
        this.ownerName = player.getName().getString();
        setChanged();
    }

    public String getOwnerName() {
        return ownerName;
    }

    public boolean isOwner(Player player) {
        if (ownerID != null && ownerID.equals(player.getUUID())) {
            return true;
        }
        if (ownerName != null && ownerName.equals(player.getName().getString())) {
            ownerID = player.getUUID();
            setChanged();
            return true;
        }
        return false;
    }

    /** @return true if the player is the owner or holds the Vendor's Key. */
    public boolean canEdit(Player player) {
        return isOwner(player) || VendorMenu.isAdmin(player);
    }

    @Override
    public boolean canBreak(Player player) {
        return isOwner(player) || VendingBlock.getServerConfig().admin.getBreakLevel().allows(player);
    }

    public ItemStack getItem() {
        return inventory.getItem(0);
    }

    /**
     * @return the facade block, or null if the facade slot is empty or doesn't hold a valid block.
     */
    public BlockState getFacadeState() {
        ItemStack facade = inventory.getItem(1);
        return VendorBE.isValidFacade(facade) ? ((BlockItem) facade.getItem()).getBlock().defaultBlockState() : null;
    }

    private void onInventoryChanged() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            boolean hasFacade = getFacadeState() != null;
            if (getBlockState().getValue(DisplayBlock.FACADE) != hasFacade) {
                level.setBlock(getBlockPos(), getBlockState().setValue(DisplayBlock.FACADE, hasFacade), 3);
            }
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    /**
     * Puts one of the held item on display, swapping out any current item, or takes it back with an empty hand.
     * @return true if the display was used.
     */
    public boolean interact(Player player, ItemStack held) {
        ItemStack current = getItem();
        if (held.isEmpty() && current.isEmpty()) return false;

        if (level != null && !level.isClientSide()) {
            if (held.isEmpty()) {
                inventory.setItem(0, ItemStack.EMPTY);
            } else {
                inventory.setItem(0, held.copyWithCount(1));
                if (!player.getAbilities().instabuild) held.shrink(1);
            }
            if (!current.isEmpty() && !player.getInventory().add(current)) {
                player.drop(current, false);
            }
        }
        return true;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.vendingblock.display_block");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, Inventory playerInventory, Player player) {
        return new DisplayMenu(syncId, playerInventory, inventory);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!inventory.getItem(0).isEmpty()) tag.put("item", inventory.getItem(0).save(registries));
        if (!inventory.getItem(1).isEmpty()) tag.put("facade", inventory.getItem(1).save(registries));
        if (ownerID != null) tag.putUUID("ownerID", ownerID);
        if (ownerName != null) tag.putString("ownerName", ownerName);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.setItem(0, tag.contains("item") ? ItemStack.parseOptional(registries, tag.getCompound("item")) : ItemStack.EMPTY);
        inventory.setItem(1, tag.contains("facade") ? ItemStack.parseOptional(registries, tag.getCompound("facade")) : ItemStack.EMPTY);
        if (tag.hasUUID("ownerID")) ownerID = tag.getUUID("ownerID");
        if (tag.contains("ownerName")) ownerName = tag.getString("ownerName");
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    public static class Ticker<T extends DisplayBE> implements BlockEntityTicker<T> {
        @Override
        public void tick(Level level, BlockPos pos, BlockState state, T blockEntity) {
        }
    }

}
