package com.furglitch.vendingblock.network;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.menu.VendorMenu;

import dev.architectury.networking.NetworkManager;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class VendorNetwork {

    private static final ResourceLocation SET_OWNER = new ResourceLocation(VendingBlock.MOD_ID, "set_owner");
    private static final ResourceLocation SET_GHOST = new ResourceLocation(VendingBlock.MOD_ID, "set_ghost");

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
