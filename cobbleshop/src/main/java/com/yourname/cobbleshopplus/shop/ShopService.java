package com.yourname.cobbleshopplus.shop;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.gui.GuiManager;
import com.yourname.cobbleshopplus.sell.SellMenu;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ShopService {
    private ShopService() {
    }

    public static void openMain(ServerPlayerEntity player) {
        if (!ConfigManager.config().shop.enabled) {
            TextUtil.send(player, "The shop is disabled.");
            return;
        }
        GuiManager.open(new ShopMainMenu(player));
    }

    public static void openCategory(ServerPlayerEntity player, String categoryId) {
        ShopCategory category = ConfigManager.categories().get(categoryId);
        if (category == null || !category.enabled) {
            TextUtil.send(player, "Unknown shop category: " + categoryId);
            return;
        }
        GuiManager.open(new ShopCategoryMenu(player, category, 0));
    }

    public static void openSell(ServerPlayerEntity player) {
        if (!ConfigManager.config().sell.enabled) {
            TextUtil.send(player, "Selling is disabled.");
            return;
        }
        GuiManager.open(new SellMenu(player));
    }
}
