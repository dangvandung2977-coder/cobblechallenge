package com.yourname.cobbleshopplus.sell;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.InventoryUtil;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import com.yourname.cobbleshopplus.economy.EconomyService;
import com.yourname.cobbleshopplus.economy.TransactionLogService;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class SellService {
    private SellService() {
    }

    public static SellResult sellHand(ServerPlayerEntity player) {
        if (!EconomyService.enabled()) {
            return SellResult.fail("Selling is disabled because no economy backend is available.");
        }
        ItemStack hand = player.getMainHandStack();
        if (hand.isEmpty()) {
            return SellResult.fail("Hold an item to sell it.");
        }
        long unitPrice = ConfigManager.sellPrices().priceFor(hand, ConfigManager.config());
        if (unitPrice <= 0) {
            return SellResult.fail("This item cannot be sold.");
        }
        int count = hand.getCount();
        ItemStack removed = hand.split(count);
        long total = unitPrice * count;
        if (!EconomyService.deposit(player, total)) {
            InventoryUtil.returnOrDrop(player, removed);
            return SellResult.fail("Sale failed. Your item was returned.");
        }
        TransactionLogService.sell(player, ItemIdUtil.id(removed), count, total);
        return SellResult.ok(count, total, "Sold " + count + " items for " + EconomyService.format(total) + ".");
    }

    public static SellResult sellAll(ServerPlayerEntity player, String groupId) {
        if (!EconomyService.enabled()) {
            return SellResult.fail("Selling is disabled because no economy backend is available.");
        }
        PlayerInventory inventory = player.getInventory();
        Map<String, Long> group = groupId == null || groupId.isBlank() ? Map.of() : ConfigManager.sellPrices().group(groupId);
        List<SaleLine> lines = new ArrayList<>();
        long total = 0;
        int totalItems = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            String itemId = ItemIdUtil.id(stack);
            if (!group.isEmpty() && !group.containsKey(itemId)) {
                continue;
            }
            long unitPrice = group.isEmpty() ? ConfigManager.sellPrices().priceFor(stack, ConfigManager.config()) : group.getOrDefault(itemId, 0L);
            if (unitPrice <= 0 || ConfigManager.sellPrices().priceFor(stack, ConfigManager.config()) <= 0) {
                continue;
            }
            lines.add(new SaleLine(slot, itemId, stack.getCount(), unitPrice));
            total += unitPrice * stack.getCount();
            totalItems += stack.getCount();
        }
        if (lines.isEmpty()) {
            return SellResult.fail("No sellable items found.");
        }
        List<ItemStack> removed = new ArrayList<>();
        for (SaleLine line : lines) {
            ItemStack stack = inventory.getStack(line.slot());
            if (stack.isEmpty() || stack.getCount() < line.count() || !ItemIdUtil.id(stack).equals(line.itemId())) {
                for (ItemStack item : removed) {
                    InventoryUtil.returnOrDrop(player, item);
                }
                return SellResult.fail("Inventory changed during sale. No money was deposited.");
            }
            removed.add(stack.split(line.count()));
        }
        if (!EconomyService.deposit(player, total)) {
            for (ItemStack item : removed) {
                InventoryUtil.returnOrDrop(player, item);
            }
            return SellResult.fail("Sale failed. Your items were returned.");
        }
        for (SaleLine line : lines) {
            TransactionLogService.sell(player, line.itemId(), line.count(), line.unitPrice() * line.count());
        }
        return SellResult.ok(totalItems, total, "Sold " + totalItems + " items for " + EconomyService.format(total) + ".");
    }

    public static SellResult sellStacks(ServerPlayerEntity player, List<ItemStack> stacks) {
        if (!EconomyService.enabled()) {
            return SellResult.fail("Selling is disabled because no economy backend is available.");
        }
        long total = 0;
        int totalItems = 0;
        for (ItemStack stack : stacks) {
            long unit = ConfigManager.sellPrices().priceFor(stack, ConfigManager.config());
            if (unit > 0) {
                total += unit * stack.getCount();
                totalItems += stack.getCount();
            }
        }
        if (total <= 0) {
            return SellResult.fail("This item cannot be sold.");
        }
        if (!EconomyService.deposit(player, total)) {
            return SellResult.fail("Sale failed. Your items were returned.");
        }
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                long unit = ConfigManager.sellPrices().priceFor(stack, ConfigManager.config());
                if (unit > 0) {
                    TransactionLogService.sell(player, ItemIdUtil.id(stack), stack.getCount(), unit * stack.getCount());
                }
            }
        }
        return SellResult.ok(totalItems, total, "Sold " + totalItems + " items for " + EconomyService.format(total) + ".");
    }

    private record SaleLine(int slot, String itemId, int count, long unitPrice) {
    }
}
