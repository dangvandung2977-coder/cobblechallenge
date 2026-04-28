package com.yourname.cobbleshopplus.shop;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.InventoryUtil;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.economy.EconomyService;
import com.yourname.cobbleshopplus.economy.TransactionLogService;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ShopPurchaseService {
    private ShopPurchaseService() {
    }

    public static void buy(ServerPlayerEntity player, ShopItemEntry entry, int units) {
        if (!EconomyService.enabled()) {
            TextUtil.send(player, "Buying and selling are disabled because no economy backend is available.");
            return;
        }
        if (entry.buyPrice <= 0) {
            TextUtil.send(player, "This item is not buyable.");
            return;
        }
        units = Math.max(1, units);
        long price = taxed(entry.buyPrice) * units;
        int amount = Math.max(1, entry.amount) * units;
        ItemStack stack = ItemIdUtil.stack(entry.item, amount);
        if (stack.isEmpty()) {
            TextUtil.send(player, "This shop item is invalid: " + entry.item);
            return;
        }
        if (!EconomyService.has(player, price)) {
            TextUtil.send(player, "You do not have enough money.");
            return;
        }
        if (!InventoryUtil.canInsert(player, stack)) {
            TextUtil.send(player, "Your inventory is full.");
            return;
        }
        if (!EconomyService.withdraw(player, price)) {
            TextUtil.send(player, "You do not have enough money.");
            return;
        }
        if (!InventoryUtil.give(player, stack)) {
            EconomyService.deposit(player, price);
            TextUtil.send(player, "Your inventory is full.");
            return;
        }
        TransactionLogService.buy(player, entry.item, amount, price);
        TextUtil.send(player, "You bought " + amount + "x " + displayName(entry) + " for " + EconomyService.format(price) + ".");
    }

    public static int maxAffordableUnits(ServerPlayerEntity player, ShopItemEntry entry) {
        if (entry.buyPrice <= 0) {
            return 0;
        }
        long unitPrice = taxed(entry.buyPrice);
        long balance = EconomyService.getBalance(player);
        int affordable = (int) Math.min(64, balance / Math.max(1, unitPrice));
        int best = 0;
        for (int units = 1; units <= affordable; units++) {
            ItemStack stack = ItemIdUtil.stack(entry.item, Math.max(1, entry.amount) * units);
            if (!InventoryUtil.canInsert(player, stack)) {
                break;
            }
            best = units;
        }
        return best;
    }

    private static long taxed(long price) {
        if (ConfigManager.config().shop.taxPercent <= 0) {
            return price;
        }
        return Math.max(0, price + Math.round(price * (ConfigManager.config().shop.taxPercent / 100.0)));
    }

    private static String displayName(ShopItemEntry entry) {
        return entry.displayName == null || entry.displayName.isBlank() ? TextUtil.humanizeId(entry.item) : entry.displayName;
    }
}
