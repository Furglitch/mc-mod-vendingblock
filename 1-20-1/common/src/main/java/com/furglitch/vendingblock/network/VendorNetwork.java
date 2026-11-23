package com.furglitch.vendingblock.network;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.menu.VendorMenu;

import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public class VendorNetwork {

    private static final ResourceLocation SET_OWNER = new ResourceLocation(VendingBlock.MOD_ID, "set_owner");

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, SET_OWNER, (buf, context) -> {
            String name = buf.readUtf(16);
            context.queue(() -> setOwner(context.getPlayer(), name));
        });
    }

    public static void sendSetOwner(String name) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf(name, 16);
        NetworkManager.sendToServer(SET_OWNER, buf);
    }

    private static void setOwner(Player player, String name) {
        if (!player.hasPermissions(2) || !name.matches("[A-Za-z0-9_]{1,16}")) return;
        if (player.containerMenu instanceof VendorMenu menu && menu.blockEntity != null) {
            menu.blockEntity.setOwnerName(name);
            player.sendSystemMessage(Component.translatable("msg.vendingblock.owner", name));
        }
    }
}
