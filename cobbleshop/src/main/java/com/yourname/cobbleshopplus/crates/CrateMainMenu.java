package com.yourname.cobbleshopplus.crates;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.PermissionUtil;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.gui.GuiItemBuilder;
import com.yourname.cobbleshopplus.gui.GuiMenu;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class CrateMainMenu extends GuiMenu {
    public CrateMainMenu(ServerPlayerEntity player) {
        super(player, 6, Text.literal("PokeCrates"));
    }

    @Override
    public void build() {
        fill(ConfigManager.config().crates.fillerItem);
        for (CrateConfig crate : ConfigManager.crates().values()) {
            int slot = crate.slot >= 0 ? crate.slot : nextFreeSlot();
            long keys = CrateKeyService.get(player, crate.requiredKey);
            button(slot, GuiItemBuilder.of(crate.icon)
                    .name(crate.displayName, Formatting.LIGHT_PURPLE)
                    .lore("Crate ID: " + crate.id)
                    .lore("Required key: " + crate.requiredKey)
                    .lore("Your keys: " + keys, Formatting.YELLOW)
                    .lore("Rewards: " + crate.rewards.size())
                    .lore("Left-click: open one", Formatting.GREEN)
                    .lore("Shift-left: open many", Formatting.GREEN)
                    .lore("Right-click: preview", Formatting.AQUA)
                    .build(), ctx -> {
                if (!crate.permission.isBlank() && !PermissionUtil.player(ctx.player().getCommandSource(), crate.permission)) {
                    TextUtil.send(ctx.player(), "You do not have permission to open this crate.");
                    return;
                }
                if (ctx.right()) {
                    CrateService.preview(ctx.player(), crate.id);
                    return;
                }
                int count = ctx.shiftLeft() ? ConfigManager.config().crates.maxMassOpen : 1;
                CrateService.openCrate(ctx.player(), crate.id, count);
                refresh();
            });
        }
        button(49, GuiItemBuilder.of(ConfigManager.config().crates.closeItem).name("Close", Formatting.RED).build(), ctx -> ctx.player().closeHandledScreen());
    }

    private int nextFreeSlot() {
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (!buttons.containsKey(slot) && slot != 49) {
                return slot;
            }
        }
        return 10;
    }
}
