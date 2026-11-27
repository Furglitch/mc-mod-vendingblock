package com.furglitch.vendingblock.network;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.config.ConfigServer;
import com.furglitch.vendingblock.menu.VendorMenu;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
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

    private static ConfigServer.Animation.ItemMode serverItemMode;

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SetOwnerPayload.TYPE, SetOwnerPayload.CODEC,
            (payload, context) -> context.queue(() -> setOwner(context.getPlayer(), payload.name())));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SetGhostPayload.TYPE, SetGhostPayload.CODEC,
            (payload, context) -> context.queue(() -> setGhost(context.getPlayer(), payload.slot(), payload.stack())));

        // Server animation mode, sent on join
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(AnimationPayload.TYPE, AnimationPayload.CODEC);
        }
        PlayerEvent.PLAYER_JOIN.register(player ->
            NetworkManager.sendToPlayer(player, new AnimationPayload(VendingBlock.getServerConfig().animation.getItemMode().ordinal())));
    }

    public static void initClient() {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, AnimationPayload.TYPE, AnimationPayload.CODEC,
            (payload, context) -> context.queue(() -> setServerItemMode(payload.mode())));
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> serverItemMode = null);
    }

    public static void sendSetOwner(String name) {
        NetworkManager.sendToServer(new SetOwnerPayload(name));
    }

    public static void sendSetGhost(int slot, ItemStack stack) {
        NetworkManager.sendToServer(new SetGhostPayload(slot, stack));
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
        if (!player.hasPermissions(2) || !name.matches("[A-Za-z0-9_]{1,16}")) return;
        if (player.containerMenu instanceof VendorMenu menu && menu.blockEntity != null) {
            menu.blockEntity.setOwnerName(name);
            player.sendSystemMessage(Component.translatable("msg.vendingblock.owner", name));
        }
    }

    private static void setGhost(Player player, int slot, ItemStack stack) {
        if (player.containerMenu instanceof VendorMenu menu && menu.blockEntity != null && menu.stillValid(player)) {
            menu.setGhost(slot, stack);
        }
    }
}
