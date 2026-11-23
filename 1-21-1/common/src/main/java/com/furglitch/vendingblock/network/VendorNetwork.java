package com.furglitch.vendingblock.network;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.menu.VendorMenu;

import dev.architectury.networking.NetworkManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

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

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SetOwnerPayload.TYPE, SetOwnerPayload.CODEC,
            (payload, context) -> context.queue(() -> setOwner(context.getPlayer(), payload.name())));
    }

    public static void sendSetOwner(String name) {
        NetworkManager.sendToServer(new SetOwnerPayload(name));
    }

    private static void setOwner(Player player, String name) {
        if (!player.hasPermissions(2) || !name.matches("[A-Za-z0-9_]{1,16}")) return;
        if (player.containerMenu instanceof VendorMenu menu && menu.blockEntity != null) {
            menu.blockEntity.setOwnerName(name);
            player.sendSystemMessage(Component.translatable("msg.vendingblock.owner", name));
        }
    }
}
