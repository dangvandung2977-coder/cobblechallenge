package com.yourname.cobbleshopplus.shop;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.config.LoadReport;
import com.yourname.cobbleshopplus.economy.EconomyService;
import net.minecraft.server.MinecraftServer;

public final class ShopReloadService {
    private ShopReloadService() {
    }

    public static LoadReport reload(MinecraftServer server) {
        LoadReport report = ConfigManager.load(server);
        EconomyService.reload();
        return report;
    }
}
