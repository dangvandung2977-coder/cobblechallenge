package com.yourname.cobbleshopplus.shop;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import com.yourname.cobbleshopplus.economy.EconomyService;
import com.yourname.cobbleshopplus.gui.GuiItemBuilder;
import com.yourname.cobbleshopplus.gui.PagedGuiMenu;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class ShopCategoryMenu extends PagedGuiMenu {
    private static final int[] ITEM_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    };

    private final ShopCategory category;

    public ShopCategoryMenu(ServerPlayerEntity player, ShopCategory category, int page) {
        super(player, category.safeRows(), Text.literal(category.displayName), page);
        this.category = category;
    }

    @Override
    public void build() {
        fill(ConfigManager.config().shop.fillerItem);
        List<ShopItemEntry> enabled = category.items.stream().filter(entry -> entry.enabled).toList();
        int pageSize = ITEM_SLOTS.length;
        int start = page * pageSize;
        for (int i = 0; i < pageSize && start + i < enabled.size(); i++) {
            ShopItemEntry entry = enabled.get(start + i);
            int slot = ITEM_SLOTS[i];
            button(slot, iconFor(entry), ctx -> {
                int units = unitsForClick(entry, ctx.shiftLeft(), ctx.shiftRight());
                if (units <= 0) {
                    return;
                }
                ShopPurchaseService.buy(ctx.player(), entry, units);
                refresh();
            });
        }
        button(rows * 9 - 5, backIcon(), ctx -> ShopService.openMain(ctx.player()));
        pagingButtons(page > 0, start + pageSize < enabled.size());
    }

    private ItemStack iconFor(ShopItemEntry entry) {
        long balance = EconomyService.getBalance(player);
        long unitPrice = Math.max(0, entry.buyPrice);
        return GuiItemBuilder.of(entry.item)
                .amount(Math.max(1, entry.amount))
                .name(entry.displayName == null || entry.displayName.isBlank() ? entry.id : entry.displayName, Formatting.AQUA)
                .lore("Item ID: " + entry.item)
                .lore("Amount: " + Math.max(1, entry.amount))
                .lore("Buy price: " + EconomyService.format(unitPrice), Formatting.GOLD)
                .lore("Balance: " + EconomyService.format(balance), Formatting.YELLOW)
                .lore("Left-click: buy one entry", Formatting.GREEN)
                .lore("Shift-left: buy 16 entries", Formatting.GREEN)
                .lore("Right-click: buy one entry", Formatting.GREEN)
                .lore("Shift-right: buy max", Formatting.GREEN)
                .build();
    }

    private int unitsForClick(ShopItemEntry entry, boolean shiftLeft, boolean shiftRight) {
        if (shiftRight && ConfigManager.config().shop.allowBuyMax) {
            return ShopPurchaseService.maxAffordableUnits(player, entry);
        }
        if (shiftLeft && ConfigManager.config().shop.allowShiftBuy) {
            return 16;
        }
        return ItemIdUtil.exists(entry.item) ? 1 : 0;
    }
}
