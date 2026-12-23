package com.furglitch.vendingblock.integration.emi;

import com.furglitch.vendingblock.client.screen.DisplayScreen;
import com.furglitch.vendingblock.client.screen.VendorScreen;
import com.furglitch.vendingblock.menu.GhostMenu;
import com.furglitch.vendingblock.network.VendorNetwork;

import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.widget.Bounds;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;

@EmiEntrypoint
public class VendorEmiPlugin implements EmiPlugin {

    @Override
    public void register(EmiRegistry registry) {
        registry.addExclusionArea(VendorScreen.class, (screen, consumer) ->
            screen.getExtraAreas().forEach(area -> consumer.accept(new Bounds(area.getX(), area.getY(), area.getWidth(), area.getHeight()))));

        registry.addDragDropHandler(VendorScreen.class, ghostHandler());
        registry.addDragDropHandler(DisplayScreen.class, ghostHandler());
    }

    private static <T extends AbstractContainerScreen<? extends GhostMenu>> EmiDragDropHandler<T> ghostHandler() {
        return new EmiDragDropHandler.SlotBased<>(
            (screen, slot) -> slot instanceof GhostMenu.GhostSlot && slot.isActive(),
            (screen, slot, ingredient) -> {
                if (ingredient.getEmiStacks().isEmpty()) return;
                ItemStack stack = ingredient.getEmiStacks().get(0).getItemStack();
                if (screen.getMenu().canGhost(slot, stack)) VendorNetwork.sendSetGhost(slot.index, stack);
            });
    }
}
