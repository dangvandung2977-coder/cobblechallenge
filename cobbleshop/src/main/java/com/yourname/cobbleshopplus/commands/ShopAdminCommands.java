package com.yourname.cobbleshopplus.commands;

import com.yourname.cobbleshopplus.config.LoadReport;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.economy.TransactionLogService;
import com.yourname.cobbleshopplus.shop.ShopReloadService;
import net.minecraft.server.command.ServerCommandSource;

public final class ShopAdminCommands {
    private ShopAdminCommands() {
    }

    public static int reload(ServerCommandSource source) {
        LoadReport report = ShopReloadService.reload(source.getServer());
        source.sendFeedback(() -> TextUtil.prefixed("Shop config reloaded. " + report.shopSummary() + "."), false);
        TransactionLogService.admin("SHOP_RELOAD admin=" + source.getName());
        return 1;
    }
}
