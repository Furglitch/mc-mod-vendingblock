package com.furglitch.vendingblock.ledger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.network.VendorNetwork.Notification;

import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Each owner's sales history, saved with the world. */
public class LedgerData extends SavedData {

    private static final String NAME = VendingBlock.MOD_ID + "_ledger";

    private final Map<UUID, List<LedgerEntry>> entries = new HashMap<>();
    private final Map<UUID, Long> lastRead = new HashMap<>();

    public static void init() {
        // Remind owners of sales made while they were away
        PlayerEvent.PLAYER_JOIN.register(player -> {
            int unread = get(player.server).unread(player.getUUID());
            if (unread > 0) player.sendSystemMessage(Component.translatable("msg.vendingblock.ledger.unread", unread));
        });
    }

    public static LedgerData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(LedgerData::new, LedgerData::load, null), NAME);
    }

    /** Records a sale in the vendor owner's ledger. */
    public static void record(VendorBE vendor, Player buyer, Notification kind, ItemStack product, ItemStack price) {
        if (vendor.getOwnerID() == null || vendor.getLevel() == null || vendor.getLevel().getServer() == null) return;
        LedgerEntry entry = new LedgerEntry(System.currentTimeMillis(), kind, buyer.getName().getString(),
            product.copy(), price.copy(), vendor.getBlockPos(), vendor.getLevel().dimension().location().toString());
        get(vendor.getLevel().getServer()).add(vendor.getOwnerID(), entry);
    }

    private void add(UUID owner, LedgerEntry entry) {
        List<LedgerEntry> list = entries.computeIfAbsent(owner, id -> new ArrayList<>());
        list.add(entry);
        int max = Math.max(1, VendingBlock.getServerConfig().admin.getLedgerSize());
        while (list.size() > max) list.remove(0);
        setDirty();
    }

    public int unread(UUID owner) {
        long read = lastRead.getOrDefault(owner, 0L);
        return (int) entries.getOrDefault(owner, List.of()).stream().filter(e -> e.time() > read).count();
    }

    /**
     * Marks the owner's ledger as read.
     * @return the time it was last read before this.
     */
    public long markRead(UUID owner) {
        Long previous = lastRead.put(owner, System.currentTimeMillis());
        setDirty();
        return previous == null ? 0 : previous;
    }

    public ListTag saveEntries(UUID owner, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (LedgerEntry entry : entries.getOrDefault(owner, List.of())) list.add(entry.save(registries));
        return list;
    }

    public static List<LedgerEntry> loadEntries(ListTag list, HolderLookup.Provider registries) {
        List<LedgerEntry> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) result.add(LedgerEntry.load(list.getCompound(i), registries));
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag owners = new ListTag();
        for (UUID owner : entries.keySet()) {
            CompoundTag ownerTag = new CompoundTag();
            ownerTag.putUUID("owner", owner);
            ownerTag.putLong("lastRead", lastRead.getOrDefault(owner, 0L));
            ownerTag.put("entries", saveEntries(owner, registries));
            owners.add(ownerTag);
        }
        tag.put("owners", owners);
        return tag;
    }

    private static LedgerData load(CompoundTag tag, HolderLookup.Provider registries) {
        LedgerData data = new LedgerData();
        ListTag owners = tag.getList("owners", Tag.TAG_COMPOUND);
        for (int i = 0; i < owners.size(); i++) {
            CompoundTag ownerTag = owners.getCompound(i);
            UUID owner = ownerTag.getUUID("owner");
            data.lastRead.put(owner, ownerTag.getLong("lastRead"));
            data.entries.put(owner, loadEntries(ownerTag.getList("entries", Tag.TAG_COMPOUND), registries));
        }
        return data;
    }
}
