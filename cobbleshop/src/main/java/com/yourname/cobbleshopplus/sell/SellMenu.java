package com.yourname.cobbleshopplus.sell;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.PermissionUtil;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.gui.GuiItemBuilder;
import com.yourname.cobbleshopplus.gui.GuiMenu;
import com.yourname.cobbleshopplus.gui.GuiManager;
import com.yourname.cobbleshopplus.shop.ShopService;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class SellMenu extends GuiMenu {
    public SellMenu(ServerPlayerEntity player) {
        super(player, 6, Text.literal("Sell Items"));
    }

    @Override
    public void build() {
        fill(ConfigManager.config().shop.fillerItem);
        button(10, GuiItemBuilder.of("minecraft:gold_nugget").name("Sell Hand", Formatting.GOLD).lore("Sell the item in your hand").build(),
                ctx -> runIfAllowed(ctx.player(), () -> SellService.sellHand(ctx.player())));
        button(12, GuiItemBuilder.of("minecraft:chest").name("Sell All Matching Items", Formatting.GOLD).lore("Sell all valid inventory items").build(),
                ctx -> runIfAllowed(ctx.player(), () -> SellService.sellAll(ctx.player(), "")));
        button(14, GuiItemBuilder.of("cobblemon:oran_berry").name("Sell All Cobblemon Drops", Formatting.GOLD).build(),
                ctx -> runIfAllowed(ctx.player(), () -> SellService.sellAll(ctx.player(), "cobblemon_drops")));
        button(16, GuiItemBuilder.of("minecraft:diamond").name("Sell All Ores", Formatting.GOLD).build(),
                ctx -> runIfAllowed(ctx.player(), () -> SellService.sellAll(ctx.player(), "ores")));
        button(28, GuiItemBuilder.of("minecraft:wheat").name("Sell All Farm Items", Formatting.GOLD).build(),
                ctx -> runIfAllowed(ctx.player(), () -> SellService.sellAll(ctx.player(), "farm")));
        button(30, GuiItemBuilder.of("minecraft:rotten_flesh").name("Sell All Junk", Formatting.GOLD).build(),
                ctx -> runIfAllowed(ctx.player(), () -> SellService.sellAll(ctx.player(), "junk")));
        button(32, GuiItemBuilder.of("minecraft:hopper").name("Sell Inventory Preview", Formatting.AQUA).lore("Open the drop-zone sell menu").build(),
                ctx -> {
                    if (!ConfigManager.config().sell.sellDropZoneEnabled) {
                        TextUtil.send(ctx.player(), "The sell drop zone is disabled.");
                        return;
                    }
                    GuiManager.open(new SellDropZoneMenu(ctx.player()));
                });
        button(49, backIcon(), ctx -> ShopService.openMain(ctx.player()));
    }

    private void runIfAllowed(ServerPlayerEntity player, java.util.function.Supplier<SellResult> action) {
        if (!PermissionUtil.player(player.getCommandSource(), "cobbleshop.sell")) {
            TextUtil.send(player, "You do not have permission to sell items.");
            return;
        }
        SellResult result = action.get();
        TextUtil.send(player, result.message());
        refresh();
    }
}
