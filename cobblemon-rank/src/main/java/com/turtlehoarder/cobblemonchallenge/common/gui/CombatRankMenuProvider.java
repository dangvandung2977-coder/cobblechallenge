/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.gui.CombatRankMenu;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankPlayerData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CombatRankMenuProvider
implements NamedScreenHandlerFactory {
    private static final int[] RANK_SLOTS = new int[]{10, 11, 12, 13, 14, 15, 16};
    private static final int PROFILE_SLOT = 4;
    private static final int STATS_SLOT = 22;
    private static final int FOOTER_SLOT = 31;
    private final ServerPlayerEntity player;

    public CombatRankMenuProvider(ServerPlayerEntity player) {
        this.player = player;
    }

    @NotNull
    public Text getDisplayName() {
        return Text.literal((String)"Combat Rank Dashboard");
    }

    @Nullable
    public ScreenHandler createMenu(int containerId, PlayerInventory inventory, PlayerEntity ignored) {
        CombatRankMenu menu = new CombatRankMenu(containerId, inventory);
        this.fillBackground(menu);
        CombatRankPlayerData data = this.fillPlayerStats(menu);
        this.fillRankLadder(menu, data);
        return menu;
    }

    private void fillBackground(CombatRankMenu menu) {
        for (int slot = 0; slot < 36; ++slot) {
            ItemStack filler = slot < 9 ? new ItemStack((ItemConvertible)Items.BLUE_STAINED_GLASS_PANE) : (slot >= 27 ? new ItemStack((ItemConvertible)Items.CYAN_STAINED_GLASS_PANE) : new ItemStack((ItemConvertible)Items.BLACK_STAINED_GLASS_PANE));
            filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)" "));
            menu.setStackInSlot(slot, menu.getRevision(), filler);
        }
    }

    private CombatRankPlayerData fillPlayerStats(CombatRankMenu menu) {
        CombatRankManager manager = CombatRankManager.INSTANCE;
        CombatRankPlayerData data = manager.getPlayerData(this.player.getUuid());
        if (data == null) {
            return null;
        }
        CombatRank rank = data.getCurrentRankEnum();
        ItemStack rankItem = new ItemStack((ItemConvertible)Items.NETHER_STAR);
        ArrayList<Text> lore = new ArrayList<Text>();
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Overall ELO: " + String.valueOf(Formatting.WHITE) + data.getElo())));
        lore.add(Text.literal((String)(String.valueOf(Formatting.AQUA) + "Solo ELO: " + String.valueOf(Formatting.WHITE) + data.getSoloElo() + String.valueOf(Formatting.GRAY) + " (" + data.getSoloWins() + "W/" + data.getSoloLosses() + "L)")));
        lore.add(Text.literal((String)(String.valueOf(Formatting.LIGHT_PURPLE) + "Duo ELO: " + String.valueOf(Formatting.WHITE) + data.getDuoElo() + String.valueOf(Formatting.GRAY) + " (" + data.getDuoWins() + "W/" + data.getDuoLosses() + "L)")));
        lore.add(Text.literal((String)"Highest: ").formatted(Formatting.GRAY).append(manager.getDisplayRankComponent(data.getHighestRankEnum())));
        lore.add(Text.literal((String)(String.valueOf(Formatting.GOLD) + "Use /combatrank rewards to claim rank rewards")));
        rankItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)"Combat Profile: ").formatted(Formatting.GOLD).append(manager.getDisplayRankComponent(rank)));
        rankItem.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(4, menu.getRevision(), rankItem);
        ItemStack statsItem = new ItemStack((ItemConvertible)Items.BOOK);
        ArrayList<Text> statsLore = new ArrayList<Text>();
        int totalGames = data.getWins() + data.getLosses();
        int winRate = totalGames == 0 ? 0 : (int)Math.round((double)data.getWins() * 100.0 / (double)totalGames);
        statsLore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Total Games: " + String.valueOf(Formatting.WHITE) + totalGames)));
        statsLore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Win Rate: " + String.valueOf(Formatting.WHITE) + winRate + "%")));
        statsLore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Solo Rank: ")).append(manager.getDisplayRankComponent(data.getSoloRankEnum())));
        statsLore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Duo Rank: ")).append(manager.getDisplayRankComponent(data.getDuoRankEnum())));
        statsLore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Season: " + String.valueOf(Formatting.WHITE) + (manager.getConfig() == null ? "-" : manager.getConfig().getSeasonId()))));
        statsLore.add(Text.literal((String)(String.valueOf(Formatting.AQUA) + "Use /combatrank top to view leaderboard")));
        statsItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + "Battle Summary")));
        statsItem.set(DataComponentTypes.LORE, new LoreComponent(statsLore));
        menu.setStackInSlot(22, menu.getRevision(), statsItem);
        ItemStack footer = new ItemStack((ItemConvertible)Items.CHEST);
        footer.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GREEN) + "Rewards")));
        footer.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal((String)(String.valueOf(Formatting.WHITE) + "Open reward menu with:")), Text.literal((String)(String.valueOf(Formatting.GOLD) + "/combatrank rewards")))));
        menu.setStackInSlot(31, menu.getRevision(), footer);
        return data;
    }

    private void fillRankLadder(CombatRankMenu menu, CombatRankPlayerData data) {
        CombatRankManager manager = CombatRankManager.INSTANCE;
        if (manager.getConfig() == null || data == null) {
            return;
        }
        for (int index = 0; index < CombatRank.values().length && index < RANK_SLOTS.length; ++index) {
            CombatRank rank = CombatRank.values()[index];
            boolean unlocked = data.getElo() >= manager.getConfig().getMinimumEloForRank(rank);
            ItemStack rankItem = new ItemStack((ItemConvertible)(unlocked ? Items.LIME_STAINED_GLASS_PANE : Items.GRAY_STAINED_GLASS_PANE));
            ArrayList<Text> lore = new ArrayList<Text>();
            lore.add(Text.literal((String)(String.valueOf(Formatting.GRAY) + "Min ELO: " + manager.getConfig().getMinimumEloForRank(rank))));
            lore.add(Text.literal((String)(unlocked ? String.valueOf(Formatting.GREEN) + "Status: Unlocked" : String.valueOf(Formatting.DARK_GRAY) + "Status: Locked")));
            rankItem.set(DataComponentTypes.CUSTOM_NAME, manager.getDisplayRankComponent(rank));
            rankItem.set(DataComponentTypes.LORE, new LoreComponent(lore));
            menu.setStackInSlot(RANK_SLOTS[index], menu.getRevision(), rankItem);
        }
    }
}

