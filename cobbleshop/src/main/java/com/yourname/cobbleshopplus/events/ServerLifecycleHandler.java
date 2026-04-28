package com.yourname.cobbleshopplus.events;

import com.yourname.cobbleshopplus.CobbleShopPlusMod;
import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.config.LoadReport;
import com.yourname.cobbleshopplus.crates.CrateKeyService;
import com.yourname.cobbleshopplus.crates.CrateStatsStorage;
import com.yourname.cobbleshopplus.economy.EconomyService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public final class ServerLifecycleHandler {
    private ServerLifecycleHandler() {
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            LoadReport report = ConfigManager.load(server);
            EconomyService.reload();
            CrateKeyService.load();
            CrateStatsStorage.load();
            CobbleShopPlusMod.LOGGER.info("CobbleShopPlus loaded: categories={}, shopItems={}, sellPrices={}, crates={}, rewards={}, pools={}, warnings={}",
                    report.categories, report.shopItems, report.sellPrices, report.crates, report.crateRewards, report.pokemonPools, report.warningCount());
            for (String warning : report.warnings) {
                CobbleShopPlusMod.LOGGER.warn(warning);
            }
        });
    }
}
