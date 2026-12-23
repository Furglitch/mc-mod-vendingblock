package com.furglitch.vendingblock.ledger;

import com.furglitch.vendingblock.network.VendorNetwork.Notification;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** One sale in an owner's ledger. */
public record LedgerEntry(long time, Notification kind, String buyer, ItemStack product, ItemStack price, BlockPos pos, String dimension) {

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("time", time);
        tag.putInt("kind", kind.ordinal());
        tag.putString("buyer", buyer);
        if (!product.isEmpty()) tag.put("product", product.save(new CompoundTag()));
        if (!price.isEmpty()) tag.put("price", price.save(new CompoundTag()));
        tag.putLong("pos", pos.asLong());
        tag.putString("dimension", dimension);
        return tag;
    }

    public static LedgerEntry load(CompoundTag tag) {
        return new LedgerEntry(
            tag.getLong("time"),
            Notification.values()[tag.getInt("kind")],
            tag.getString("buyer"),
            tag.contains("product") ? ItemStack.of(tag.getCompound("product")) : ItemStack.EMPTY,
            tag.contains("price") ? ItemStack.of(tag.getCompound("price")) : ItemStack.EMPTY,
            BlockPos.of(tag.getLong("pos")),
            tag.getString("dimension"));
    }
}
