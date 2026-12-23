package com.furglitch.vendingblock.integration.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.client.screen.DisplayScreen;
import com.furglitch.vendingblock.client.screen.VendorScreen;
import com.furglitch.vendingblock.menu.GhostMenu;
import com.furglitch.vendingblock.network.VendorNetwork;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public class VendorJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(VendorScreen.class, new IGuiContainerHandler<VendorScreen>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(VendorScreen screen) {
                return screen.getExtraAreas();
            }
        });
        registration.addGhostIngredientHandler(VendorScreen.class, new GhostHandler<>(VendorScreen::getSlotArea));
        registration.addGhostIngredientHandler(DisplayScreen.class, new GhostHandler<>(DisplayScreen::getSlotArea));
    }

    private record GhostHandler<T extends AbstractContainerScreen<? extends GhostMenu>>(BiFunction<T, Slot, Rect2i> slotArea) implements IGhostIngredientHandler<T> {

        @Override
        public <I> List<Target<I>> getTargetsTyped(T screen, ITypedIngredient<I> ingredient, boolean doStart) {
            List<Target<I>> targets = new ArrayList<>();
            ItemStack stack = ingredient.getItemStack().orElse(ItemStack.EMPTY);
            for (Slot slot : screen.getMenu().slots) {
                if (!screen.getMenu().canGhost(slot, stack)) continue;
                Rect2i area = slotArea.apply(screen, slot);
                targets.add(new Target<>() {
                    @Override
                    public Rect2i getArea() {
                        return area;
                    }

                    @Override
                    public void accept(I ignored) {
                        VendorNetwork.sendSetGhost(slot.index, stack);
                    }
                });
            }
            return targets;
        }

        @Override
        public void onComplete() {}
    }
}
