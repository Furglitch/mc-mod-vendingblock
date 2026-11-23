package com.furglitch.vendingblock.network;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.menu.VendorMenu;

import dev.architectury.networking.NetworkManager;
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

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SetOwnerPayload.TYPE, SetOwnerPayload.CODEC,
            (payload, context) -> context.queue(() -> setOwner(context.getPlayer(), payload.name())));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SetGhostPayload.TYPE, SetGhostPayload.CODEC,
            (payload, context) -> context.queue(() -> setGhost(context.getPlayer(), payload.slot(), payload.stack())));
    }

    public static void sendSetOwner(String name) {
        NetworkManager.sendToServer(new SetOwnerPayload(name));
    }

    public static void sendSetGhost(int slot, ItemStack stack) {
        NetworkManager.sendToServer(new SetGhostPayload(slot, stack));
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
