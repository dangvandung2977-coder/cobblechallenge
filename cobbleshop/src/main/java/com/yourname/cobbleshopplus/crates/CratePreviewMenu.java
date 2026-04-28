package com.yourname.cobbleshopplus.crates;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.gui.GuiItemBuilder;
import com.yourname.cobbleshopplus.gui.PagedGuiMenu;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

public class CratePreviewMenu extends PagedGuiMenu {
    private static final int PAGE_SIZE = 45;
    private final CrateConfig crate;

    public CratePreviewMenu(ServerPlayerEntity player, CrateConfig crate, int page) {
        super(player, 6, Text.literal(crate.displayName + " Preview"), page);
        this.crate = crate;
    }

    @Override
    public void build() {
        fill(ConfigManager.config().crates.fillerItem);
        List<CrateReward> rewards = crate.rewards;
        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < rewards.size(); i++) {
            CrateReward reward = rewards.get(start + i);
            icon(i, iconFor(reward));
        }
        button(49, backIcon(), ctx -> CrateService.openMain(ctx.player()));
        pagingButtons(page > 0, start + PAGE_SIZE < rewards.size());
    }

    private ItemStack iconFor(CrateReward reward) {
        String icon = switch (reward.rewardType()) {
            case ITEM -> reward.item == null || reward.item.isBlank() ? "minecraft:chest" : reward.item;
            case MONEY -> "minecraft:gold_ingot";
            case POKEMON -> "cobblemon:poke_ball";
            case COMMAND -> "minecraft:command_block";
            case KEY -> "minecraft:tripwire_hook";
            case BUNDLE -> "minecraft:bundle";
        };
        GuiItemBuilder builder = GuiItemBuilder.of(icon)
                .name(reward.id == null || reward.id.isBlank() ? reward.type : reward.id, Formatting.AQUA)
                .lore("Type: " + reward.type)
                .lore("Rarity: " + reward.rarity, Formatting.YELLOW);
        if (ConfigManager.config().crates.showChancesInPreview) {
            builder.lore("Chance: " + reward.chance + "%", Formatting.GOLD);
        }
        if (reward.rewardType() == RewardType.POKEMON) {
            builder.lore(reward.pool == null || reward.pool.isBlank() ? "Species: " + reward.species : "Pool: " + reward.pool);
        }
        return builder.build();
    }
}
