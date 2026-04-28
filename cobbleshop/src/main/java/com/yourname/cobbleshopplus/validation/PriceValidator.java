package com.yourname.cobbleshopplus.validation;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.config.LoadReport;

public class PriceValidator implements ConfigValidator {
    @Override
    public void validate(LoadReport report) {
        ConfigManager.sellPrices().exactPrices.forEach((item, price) -> {
            if (price < 0) {
                report.warnings.add("Negative sell price for " + item + ".");
            }
        });
    }
}
