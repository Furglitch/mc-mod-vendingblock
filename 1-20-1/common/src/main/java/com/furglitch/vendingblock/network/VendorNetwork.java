package com.furglitch.vendingblock.network;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.client.screen.LedgerScreen;
import com.furglitch.vendingblock.config.ConfigClient;
import com.furglitch.vendingblock.config.ConfigServer;
import com.furglitch.vendingblock.ledger.LedgerData;
import com.furglitch.vendingblock.menu.GhostMenu;
import com.furglitch.vendingblock.menu.VendorMenu;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class VendorNetwork {

    private static final ResourceLocation SET_OWNER = new ResourceLocation(VendingBlock.MOD_ID, "set_owner");
    private static final ResourceLocation SET_GHOST = new ResourceLocation(VendingBlock.MOD_ID, "set_ghost");
    private static final ResourceLocation ANIMATION = new ResourceLocation(VendingBlock.MOD_ID, "animation");
    private static final ResourceLocation NOTIFY = new ResourceLocation(VendingBlock.MOD_ID, "notify");
    private static final ResourceLocation LEDGER = new ResourceLocation(VendingBlock.MOD_ID, "ledger");

    public enum Notification { PURCHASE, GIVEAWAY, DONATION, SOLD_OUT, FULL }

    private static ConfigServer.Animation.ItemMode serverItemMode;

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_OWNER, (buf, context) -> {
            String name = buf.readUtf(16);
            context.queue(() -> setOwner(context.getPlayer(), name));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_GHOST, (buf, context) -> {
            int slot = buf.readVarInt();
            ItemStack stack = buf.readItem();
            context.queue(() -> setGhost(context.getPlayer(), slot, stack));
        });

        // Server animation mode, sent on join
        PlayerEvent.PLAYER_JOIN.register(player -> {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeVarInt(VendingBlock.getServerConfig().animation.getItemMode().ordinal());
            NetworkManager.sendToPlayer(player, ANIMATION, buf);
        });
    }

    public static void initClient() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ANIMATION, (buf, context) -> {
            int mode = buf.readVarInt();
            context.queue(() -> setServerItemMode(mode));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, NOTIFY, (buf, context) -> {
            int type = buf.readVarInt();
            Component message = buf.readComponent();
            context.queue(() -> showNotification(context.getPlayer(), type, message));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, LEDGER, (buf, context) -> {
            CompoundTag tag = buf.readNbt();
            context.queue(() -> LedgerScreen.open(tag));
        });
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> serverItemMode = null);
    }

    public static void sendSetOwner(String name) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf(name, 16);
        NetworkManager.sendToServer(SET_OWNER, buf);
    }

    public static void sendSetGhost(int slot, ItemStack stack) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(slot);
        buf.writeItem(stack);
        NetworkManager.sendToServer(SET_GHOST, buf);
    }

    /** Sends the player their ledger and marks it as read. */
    public static void sendLedger(ServerPlayer player) {
        LedgerData ledger = LedgerData.get(player.server);
        CompoundTag tag = new CompoundTag();
        tag.put("entries", ledger.saveEntries(player.getUUID()));
        tag.putLong("lastRead", ledger.markRead(player.getUUID()));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeNbt(tag);
        NetworkManager.sendToPlayer(player, LEDGER, buf);
    }

    /** Sends a notification to the vendor's owner, if they're online. Their client config decides whether it's shown. */
    public static void notifyOwner(VendorBE vendor, Player buyer, Notification type, Component message) {
        if (vendor.getOwnerID() == null || vendor.getLevel() == null || vendor.getLevel().getServer() == null) return;
        ServerPlayer owner = vendor.getLevel().getServer().getPlayerList().getPlayer(vendor.getOwnerID());
        if (owner == null || owner == buyer) return;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(type.ordinal());
        buf.writeComponent(message);
        NetworkManager.sendToPlayer(owner, NOTIFY, buf);
    }

    private static void showNotification(Player player, int type, Component message) {
        ConfigClient.Messages messages = VendingBlock.getConfig().messages;
        boolean enabled = switch (type) {
            case 0 -> messages.isMessagePurchase();
            case 1 -> messages.isMessageGiveaway();
            case 2 -> messages.isMessageDonation();
            case 3 -> messages.isMessageInvEmpty();
            default -> messages.isMessageInvFull();
        };
        if (enabled && player != null) player.displayClientMessage(message, false);
    }

    /** @return the connected server's animation mode, or the local server config when not synced. */
    public static ConfigServer.Animation.ItemMode getServerItemMode() {
        return serverItemMode != null ? serverItemMode : VendingBlock.getServerConfig().animation.getItemMode();
    }

    private static void setServerItemMode(int mode) {
        ConfigServer.Animation.ItemMode[] modes = ConfigServer.Animation.ItemMode.values();
        serverItemMode = mode >= 0 && mode < modes.length ? modes[mode] : null;
    }

    private static void setOwner(Player player, String name) {
        if (!VendorMenu.isAdmin(player) || !name.matches("[A-Za-z0-9_]{1,16}")) return;
        if (player.containerMenu instanceof VendorMenu menu && menu.blockEntity != null) {
            menu.blockEntity.setOwnerName(name);
            player.sendSystemMessage(Component.translatable("msg.vendingblock.owner", name));
        }
    }

    private static void setGhost(Player player, int slot, ItemStack stack) {
        if (player.containerMenu instanceof GhostMenu menu && menu.stillValid(player)) {
            menu.setGhost(slot, stack, player);
        }
    }
}
