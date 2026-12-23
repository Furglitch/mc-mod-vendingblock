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
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class VendorNetwork {

    public record SetOwnerPayload(String name) implements CustomPacketPayload {
        public static final Type<SetOwnerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "set_owner"));
        public static final StreamCodec<ByteBuf, SetOwnerPayload> CODEC =
            ByteBufCodecs.stringUtf8(16).map(SetOwnerPayload::new, SetOwnerPayload::name);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record SetGhostPayload(int slot, ItemStack stack) implements CustomPacketPayload {
        public static final Type<SetGhostPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "set_ghost"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SetGhostPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetGhostPayload::slot,
            ItemStack.OPTIONAL_STREAM_CODEC, SetGhostPayload::stack,
            SetGhostPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record AnimationPayload(int mode) implements CustomPacketPayload {
        public static final Type<AnimationPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "animation"));
        public static final StreamCodec<ByteBuf, AnimationPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(AnimationPayload::new, AnimationPayload::mode);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record NotifyPayload(int kind, Component message) implements CustomPacketPayload {
        public static final Type<NotifyPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "notify"));
        public static final StreamCodec<RegistryFriendlyByteBuf, NotifyPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NotifyPayload::kind,
            ComponentSerialization.STREAM_CODEC, NotifyPayload::message,
            NotifyPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record LedgerPayload(CompoundTag data) implements CustomPacketPayload {
        public static final Type<LedgerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "ledger"));
        public static final StreamCodec<ByteBuf, LedgerPayload> CODEC =
            ByteBufCodecs.COMPOUND_TAG.map(LedgerPayload::new, LedgerPayload::data);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public enum Notification { PURCHASE, GIVEAWAY, DONATION, SOLD_OUT, FULL }

    private static ConfigServer.Animation.ItemMode serverItemMode;

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SetOwnerPayload.TYPE, SetOwnerPayload.CODEC,
            (payload, context) -> context.queue(() -> setOwner(context.getPlayer(), payload.name())));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SetGhostPayload.TYPE, SetGhostPayload.CODEC,
            (payload, context) -> context.queue(() -> setGhost(context.getPlayer(), payload.slot(), payload.stack())));

        // Server animation mode, sent on join
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(AnimationPayload.TYPE, AnimationPayload.CODEC);
            NetworkManager.registerS2CPayloadType(NotifyPayload.TYPE, NotifyPayload.CODEC);
            NetworkManager.registerS2CPayloadType(LedgerPayload.TYPE, LedgerPayload.CODEC);
        }
        PlayerEvent.PLAYER_JOIN.register(player ->
            NetworkManager.sendToPlayer(player, new AnimationPayload(VendingBlock.getServerConfig().animation.getItemMode().ordinal())));
    }

    public static void initClient() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, AnimationPayload.TYPE, AnimationPayload.CODEC,
            (payload, context) -> context.queue(() -> setServerItemMode(payload.mode())));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, NotifyPayload.TYPE, NotifyPayload.CODEC,
            (payload, context) -> context.queue(() -> showNotification(context.getPlayer(), payload.kind(), payload.message())));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, LedgerPayload.TYPE, LedgerPayload.CODEC,
            (payload, context) -> context.queue(() -> LedgerScreen.open(payload.data())));
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> serverItemMode = null);
    }

    public static void sendSetOwner(String name) {
        NetworkManager.sendToServer(new SetOwnerPayload(name));
    }

    public static void sendSetGhost(int slot, ItemStack stack) {
        NetworkManager.sendToServer(new SetGhostPayload(slot, stack));
    }

    /** Sends the player their ledger and marks it as read. */
    public static void sendLedger(ServerPlayer player) {
        LedgerData ledger = LedgerData.get(player.server);
        CompoundTag tag = new CompoundTag();
        tag.put("entries", ledger.saveEntries(player.getUUID(), player.registryAccess()));
        tag.putLong("lastRead", ledger.markRead(player.getUUID()));
        NetworkManager.sendToPlayer(player, new LedgerPayload(tag));
    }

    /** Sends a notification to the vendor's owner, if they're online. Their client config decides whether it's shown. */
    public static void notifyOwner(VendorBE vendor, Player buyer, Notification type, Component message) {
        if (vendor.getOwnerID() == null || vendor.getLevel() == null || vendor.getLevel().getServer() == null) return;
        ServerPlayer owner = vendor.getLevel().getServer().getPlayerList().getPlayer(vendor.getOwnerID());
        if (owner == null || owner == buyer) return;
        NetworkManager.sendToPlayer(owner, new NotifyPayload(type.ordinal(), message));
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
