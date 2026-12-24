package com.furglitch.vendingblock.integration.jade;

import com.furglitch.vendingblock.block.DisplayBlock;
import com.furglitch.vendingblock.block.VendorBlock;
import com.furglitch.vendingblock.blockentity.VendorBE;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class JadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerItemStorage(VendorStorageProvider.INSTANCE, VendorBE.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(VendorComponentProvider.INSTANCE, VendorBlock.class);
        registration.registerBlockComponent(DisplayComponentProvider.INSTANCE, DisplayBlock.class);
    }
}
