package com.yourname.cobbleshopplus;

import com.yourname.cobbleshopplus.commands.CommandRegistrar;
import com.yourname.cobbleshopplus.core.ServerScheduler;
import com.yourname.cobbleshopplus.events.PlayerDisconnectHandler;
import com.yourname.cobbleshopplus.events.ServerLifecycleHandler;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CobbleShopPlusMod implements ModInitializer {
    public static final String MOD_ID = "cobbleshopplus";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CommandRegistrar.register();
        ServerScheduler.register();
        ServerLifecycleHandler.register();
        PlayerDisconnectHandler.register();
        LOGGER.info("CobbleShopPlus initialized.");
    }
}
