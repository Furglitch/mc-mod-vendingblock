package com.furglitch.vendingblock.ledger;

import com.furglitch.vendingblock.network.VendorNetwork.Notification;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** One sale in an owner's ledger. */
public record LedgerEntry(long time, Notification kind, String buyer, ItemStack product, ItemStack price, BlockPos pos, String dimension) {

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("time", time);
        tag.putInt("kind", kind.ordinal());
        tag.putString("buyer", buyer);
        if (!product.isEmpty()) tag.put("product", product.save(registries));
        if (!price.isEmpty()) tag.put("price", price.save(registries));
        tag.putLong("pos", pos.asLong());
        tag.putString("dimension", dimension);
        return tag;
    }

    public static LedgerEntry load(CompoundTag tag, HolderLookup.Provider registries) {
        return new LedgerEntry(
            tag.getLong("time"),
            Notification.values()[tag.getInt("kind")],
            tag.getString("buyer"),
            tag.contains("product") ? ItemStack.parseOptional(registries, tag.getCompound("product")) : ItemStack.EMPTY,
            tag.contains("price") ? ItemStack.parseOptional(registries, tag.getCompound("price")) : ItemStack.EMPTY,
            BlockPos.of(tag.getLong("pos")),
            tag.getString("dimension"));
    }
}
