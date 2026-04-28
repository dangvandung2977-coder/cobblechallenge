package com.yourname.cobbleshopplus.sell;

import com.yourname.cobbleshopplus.CobbleShopPlusConfig;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class SellPriceRegistry {
    public Map<String, Long> exactPrices = new LinkedHashMap<>();
    public Map<String, Map<String, Long>> groups = new LinkedHashMap<>();
    public Map<String, Double> multipliers = new LinkedHashMap<>();

    public long priceFor(ItemStack stack, CobbleShopPlusConfig config) {
        String id = ItemIdUtil.id(stack);
        if (config.sell.blacklist.stream().anyMatch(blocked -> blocked.equalsIgnoreCase(id))) {
            return 0;
        }
        if (config.sell.preventSellingNamedItems && stack.contains(DataComponentTypes.CUSTOM_NAME)) {
            return 0;
        }
        if (config.sell.preventSellingDamagedItems && stack.isDamaged()) {
            return 0;
        }
        Long exact = exactPrices.get(id);
        if (exact == null) {
            for (Map<String, Long> group : groups.values()) {
                exact = group.get(id);
                if (exact != null) {
                    break;
                }
            }
        }
        if (exact == null || exact <= 0) {
            return 0;
        }
        double multiplier = 1.0;
        for (Map.Entry<String, Double> entry : multipliers.entrySet()) {
            if (matchesPrefixOrNamespace(id, entry.getKey())) {
                multiplier *= entry.getValue();
            }
        }
        long value = Math.max(0, Math.round(exact * multiplier));
        if (config.sell.sellTaxPercent > 0) {
            value = Math.max(0, value - Math.round(value * (config.sell.sellTaxPercent / 100.0)));
        }
        return value;
    }

    public Map<String, Long> group(String group) {
        return groups.getOrDefault(group.toLowerCase(Locale.ROOT), Map.of());
    }

    public int countPrices() {
        int count = exactPrices.size();
        for (Map<String, Long> group : groups.values()) {
            count += group.size();
        }
        return count;
    }

    public Set<String> groupNames() {
        return groups.keySet();
    }

    private boolean matchesPrefixOrNamespace(String id, String pattern) {
        String normalized = pattern.toLowerCase(Locale.ROOT);
        return id.startsWith(normalized) || id.startsWith(normalized + ":");
    }
}
