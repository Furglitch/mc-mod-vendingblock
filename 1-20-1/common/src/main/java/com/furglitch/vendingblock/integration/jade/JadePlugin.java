package com.furglitch.vendingblock.integration.jade;

import com.furglitch.vendingblock.block.VendorBlock;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class JadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(VendorComponentProvider.INSTANCE, VendorBlock.class);
    }
}
