package com.yourname.cobbleshopplus.validation;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.config.LoadReport;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import com.yourname.cobbleshopplus.shop.ShopCategory;
import com.yourname.cobbleshopplus.shop.ShopItemEntry;

public class ShopConfigValidator implements ConfigValidator {
    @Override
    public void validate(LoadReport report) {
        for (ShopCategory category : ConfigManager.categories().values()) {
            for (ShopItemEntry entry : category.items) {
                if (entry.enabled && !ItemIdUtil.exists(entry.item)) {
                    report.warnings.add("Unknown shop item " + entry.item + " in category " + category.id + ".");
                }
            }
        }
    }
}
