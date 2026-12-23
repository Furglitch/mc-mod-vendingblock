package com.furglitch.vendingblock.registry;

import java.util.function.Supplier;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.item.LedgerItem;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Rarity;

public class ItemRegistry {

    private static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(VendingBlock.MOD_ID, Registries.ITEM);

    public static RegistrySupplier<Item> VENDING_BLOCK;
    public static RegistrySupplier<Item> DISPLAY_BLOCK;
    public static RegistrySupplier<Item> VENDOR_KEY;
    public static RegistrySupplier<Item> LEDGER;

    public static void init() {
        VENDING_BLOCK = registerItem("vending_block", () -> new BlockItem(BlockRegistry.VENDING_BLOCK.get(), baseProperties("vending_block")
            .arch$tab(TabRegistry.VENDOR_TAB)
        ));

        DISPLAY_BLOCK = registerItem("display_block", () -> new BlockItem(BlockRegistry.DISPLAY_BLOCK.get(), baseProperties("display_block")
            .arch$tab(TabRegistry.VENDOR_TAB)
        ));

        // Creative tab visibility is read once at startup
        VENDOR_KEY = registerItem("vendor_key", () -> {
            Item.Properties properties = baseProperties("vendor_key").stacksTo(1).rarity(Rarity.EPIC);
            if (VendingBlock.getServerConfig().admin.isCreativeKey()) properties.arch$tab(TabRegistry.VENDOR_TAB);
            return new Item(properties);
        });

        LEDGER = registerItem("ledger", () -> new LedgerItem(baseProperties("ledger").stacksTo(1)
            .arch$tab(TabRegistry.VENDOR_TAB)
        ));

        ITEMS.register();
    }

    public static RegistrySupplier<Item> registerItem(String name, Supplier<Item> item){
        return ITEMS.register(ResourceLocation.fromNamespaceAndPath(VendingBlock.MOD_ID, name), item);
    }

    public static Item.Properties baseProperties(String name){
        return new Item.Properties();
    }

}
