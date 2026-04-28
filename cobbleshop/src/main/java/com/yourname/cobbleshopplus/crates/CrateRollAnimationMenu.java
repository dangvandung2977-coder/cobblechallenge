package com.yourname.cobbleshopplus.crates;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.gui.GuiItemBuilder;
import com.yourname.cobbleshopplus.gui.GuiMenu;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class CrateRollAnimationMenu extends GuiMenu {
    private static final int CENTER = 22;
    private static final int RESULT = 31;
    private static final int[] REEL = {10, 11, 12, 13, 14, 15, 16, 25, 34, 33, 32, 31, 30, 29, 28, 19};
    private static final int[] SPARKLES = {0, 8, 45, 53, 4, 49};

    private final CrateConfig crate;
    private final CrateReward finalReward;
    private final RewardRoller roller;

    public CrateRollAnimationMenu(ServerPlayerEntity player, CrateConfig crate, CrateReward finalReward, RewardRoller roller) {
        super(player, 3, Text.literal("Opening " + crate.displayName));
        this.crate = crate;
        this.finalReward = finalReward;
        this.roller = roller;
    }

    @Override
    public void build() {
        fill("minecraft:black_stained_glass_pane");
        for (int slot : borderSlots()) {
            icon(slot, pane("minecraft:purple_stained_glass_pane", " "));
        }
        for (int slot : REEL) {
            icon(slot, pane("minecraft:gray_stained_glass_pane", " "));
        }
        icon(CENTER, GuiItemBuilder.of(crate.icon)
                .name("Opening " + crate.displayName, Formatting.LIGHT_PURPLE)
                .lore("Rolling reward...", Formatting.GRAY)
                .build());
        icon(RESULT, GuiItemBuilder.of("minecraft:clock")
                .name("Rolling...", Formatting.GOLD)
                .lore("Please wait", Formatting.GRAY)
                .build());
    }

    public void start(Runnable finish) {
        int totalTicks = Math.max(1, ConfigManager.config().crates.animationTicks);
        for (int tick = 2; tick < totalTicks; tick += 2) {
            int step = tick / 2;
            CrateService.schedule(player, tick, () -> {
                animateStep(step);
                sendUpdates();
            });
        }
        CrateService.schedule(player, totalTicks, () -> {
            showFinalReward();
            sendUpdates();
            finish.run();
        });
    }

    private void animateStep(int step) {
        for (int i = 0; i < REEL.length; i++) {
            CrateReward reward = randomReward();
            inventory.setStack(REEL[(i + step) % REEL.length], iconFor(reward, "Rolling..."));
        }
        String sparkle = step % 2 == 0 ? "minecraft:magenta_stained_glass_pane" : "minecraft:yellow_stained_glass_pane";
        for (int slot : SPARKLES) {
            inventory.setStack(slot, pane(sparkle, " "));
        }
        inventory.setStack(CENTER, GuiItemBuilder.of(crate.icon)
                .name("Opening " + crate.displayName, Formatting.GOLD)
                .lore("Tick " + step, Formatting.DARK_GRAY)
                .build());
    }

    private void showFinalReward() {
        String pane = switch (finalReward.rarity == null ? "" : finalReward.rarity.toLowerCase()) {
            case "legendary", "legendary_shiny", "mythical", "mythical_shiny" -> "minecraft:yellow_stained_glass_pane";
            case "rare", "rare_shiny", "shiny" -> "minecraft:lime_stained_glass_pane";
            case "uncommon" -> "minecraft:light_blue_stained_glass_pane";
            default -> "minecraft:purple_stained_glass_pane";
        };
        for (int slot : borderSlots()) {
            inventory.setStack(slot, pane(pane, " "));
        }
        for (int slot : REEL) {
            inventory.setStack(slot, pane("minecraft:black_stained_glass_pane", " "));
        }
        inventory.setStack(CENTER, iconFor(finalReward, "Final reward"));
        inventory.setStack(RESULT, GuiItemBuilder.of("minecraft:firework_rocket")
                .name("Reward Unlocked", Formatting.GOLD)
                .lore(finalReward.id, Formatting.YELLOW)
                .lore("Delivered after the roll finishes", Formatting.GRAY)
                .build());
    }

    private CrateReward randomReward() {
        return crate.rewards.isEmpty() ? finalReward : crate.rewards.get(roller.random().nextInt(crate.rewards.size()));
    }

    private ItemStack iconFor(CrateReward reward, String status) {
        String icon = switch (reward.rewardType()) {
            case ITEM -> reward.item == null || reward.item.isBlank() ? "minecraft:chest" : reward.item;
            case MONEY -> "minecraft:gold_ingot";
            case POKEMON -> "cobblemon:poke_ball";
            case COMMAND -> "minecraft:command_block";
            case KEY -> "minecraft:tripwire_hook";
            case BUNDLE -> "minecraft:bundle";
        };
        Formatting nameColor = reward.isRareLike() ? Formatting.GOLD : Formatting.LIGHT_PURPLE;
        return GuiItemBuilder.of(icon)
                .name(reward.id, nameColor)
                .lore(status, Formatting.GRAY)
                .lore("Type: " + reward.type, Formatting.DARK_AQUA)
                .lore("Rarity: " + reward.rarity, reward.isRareLike() ? Formatting.GOLD : Formatting.YELLOW)
                .build();
    }

    private ItemStack pane(String item, String name) {
        return GuiItemBuilder.of(item).name(name, Formatting.GRAY).build();
    }

    private int[] borderSlots() {
        return new int[]{
                0, 1, 2, 3, 4, 5, 6, 7, 8,
                9, 17, 18, 26, 27, 35, 36, 44,
                45, 46, 47, 48, 49, 50, 51, 52, 53
        };
    }
}
