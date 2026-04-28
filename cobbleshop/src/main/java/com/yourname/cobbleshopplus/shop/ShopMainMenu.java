package com.yourname.cobbleshopplus.shop;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.PermissionUtil;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.gui.GuiItemBuilder;
import com.yourname.cobbleshopplus.gui.GuiMenu;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class ShopMainMenu extends GuiMenu {
    public ShopMainMenu(ServerPlayerEntity player) {
        super(player, ConfigManager.config().shop.rows, Text.literal(ConfigManager.config().shop.title));
    }

    @Override
    public void build() {
        fill(ConfigManager.config().shop.fillerItem);
        for (ShopCategory category : ConfigManager.categories().values()) {
            if (!category.enabled) {
                continue;
            }
            int slot = category.slot >= 0 ? category.slot : nextFreeSlot();
            button(slot, GuiItemBuilder.of(category.icon)
                    .name(category.displayName, Formatting.AQUA)
                    .lore("Category ID: " + category.id)
                    .lore("Items: " + category.items.size())
                    .lore("Left-click to open", Formatting.GREEN)
                    .build(), ctx -> {
                if (!category.permission.isBlank() && !PermissionUtil.player(ctx.player().getCommandSource(), category.permission)) {
                    TextUtil.send(ctx.player(), "You do not have permission to open this category.");
                    return;
                }
                ShopService.openCategory(ctx.player(), category.id);
            });
        }
        button(31, GuiItemBuilder.of("minecraft:gold_ingot")
                .name("Sell Items", Formatting.GOLD)
                .lore("Open the sell menu", Formatting.GREEN)
                .build(), ctx -> ShopService.openSell(ctx.player()));
        button(rows * 9 - 5, closeIcon(), ctx -> ctx.player().closeHandledScreen());
    }

    private int nextFreeSlot() {
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (!buttons.containsKey(slot) && slot != 31 && slot != rows * 9 - 5) {
                return slot;
            }
        }
        return 0;
    }
}
