package com.furglitch.vendingblock.neoforge;

import com.furglitch.vendingblock.VendingBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;
import com.furglitch.vendingblock.registry.BlockEntityRegistry;
import com.furglitch.vendingblock.neoforge.registry.BlockEntityTypes;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

@Mod(VendingBlock.MOD_ID)
public final class VendingBlockNeoForge {
    public VendingBlockNeoForge(IEventBus modEventBus) {
        VendingBlock.init();
        BlockEntityTypes.initBlockEntityTypes();
        modEventBus.addListener(VendingBlockNeoForge::registerCapabilities);

        if (FMLEnvironment.dist.isClient()) {
            VendingBlockNeoForgeClient.init(modEventBus);
        }
    }

    // Lets hoppers and pipes restock vendors. The vendor's side rules stop them taking items out.
    @SuppressWarnings("unchecked")
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
            (BlockEntityType<VendorBE>) (BlockEntityType<?>) BlockEntityRegistry.VENDOR_BE.get(),
            (vendor, side) -> new SidedInvWrapper(vendor, side));
    }
}
