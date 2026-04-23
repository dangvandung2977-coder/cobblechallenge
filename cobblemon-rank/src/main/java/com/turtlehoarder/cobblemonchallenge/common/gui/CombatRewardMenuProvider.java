/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.gui;

import com.turtlehoarder.cobblemonchallenge.common.gui.CombatRewardMenu;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankConfig;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankManager;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankPlayerData;
import java.util.ArrayList;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CombatRewardMenuProvider
implements NamedScreenHandlerFactory {
    private static final int[] RANK_SLOTS = new int[]{10, 11, 12, 13, 14, 15, 16};
    private static final int CLAIM_ALL_SLOT = 22;
    private final ServerPlayerEntity player;

    public CombatRewardMenuProvider(ServerPlayerEntity player) {
        this.player = player;
    }

    @NotNull
    public Text getDisplayName() {
        return Text.literal((String)"Combat Rank Rewards");
    }

    @Nullable
    public ScreenHandler createMenu(int containerId, PlayerInventory inventory, PlayerEntity pPlayer) {
        CombatRewardMenu menu = new CombatRewardMenu(this, containerId, inventory);
        this.refresh(menu);
        return menu;
    }

    private void refresh(CombatRewardMenu menu) {
        CombatRankManager manager = CombatRankManager.INSTANCE;
        CombatRankConfig config = manager.getConfig();
        CombatRankPlayerData data = manager.getPlayerData(this.player.getUuid());
        if (config == null || data == null) {
            return;
        }
        this.fillBackground(menu);
        this.fillHeader(menu, data);
        this.fillRankRewards(menu, data, config);
        this.fillClaimButton(menu, data, config);
    }

    private void fillBackground(CombatRewardMenu menu) {
        for (int slot = 0; slot < 36; ++slot) {
            ItemStack filler = slot < 9 ? new ItemStack((ItemConvertible)Items.BLUE_STAINED_GLASS_PANE) : (slot >= 27 ? new ItemStack((ItemConvertible)Items.CYAN_STAINED_GLASS_PANE) : new ItemStack((ItemConvertible)Items.BLACK_STAINED_GLASS_PANE));
            filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)" "));
            menu.setStackInSlot(slot, menu.getRevision(), filler);
        }
    }

    private void fillHeader(CombatRewardMenu menu, CombatRankPlayerData data) {
        CombatRank currentRank = data.getCurrentRankEnum();
        CombatRankManager manager = CombatRankManager.INSTANCE;
        ItemStack info = new ItemStack((ItemConvertible)Items.NETHER_STAR);
        ArrayList<Text> lore = new ArrayList<Text>();
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Current ELO: " + String.valueOf(Formatting.WHITE) + data.getElo())));
        lore.add(Text.literal((String)"Current Rank: ").formatted(Formatting.YELLOW).append(manager.getDisplayRankComponent(currentRank)));
        lore.add(Text.literal((String)(String.valueOf(Formatting.GREEN) + "Claimed | " + String.valueOf(Formatting.GOLD) + "Claimable | " + String.valueOf(Formatting.GRAY) + "Locked")));
        lore.add(Text.literal((String)(String.valueOf(Formatting.RED) + "Unavailable: invalid reward config")));
        info.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + "Reward Progress")));
        info.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(4, menu.getRevision(), info);
    }

    private void fillRankRewards(CombatRewardMenu menu, CombatRankPlayerData data, CombatRankConfig config) {
        CombatRankManager manager = CombatRankManager.INSTANCE;
        for (int index = 0; index < CombatRank.values().length && index < RANK_SLOTS.length; ++index) {
            CombatRank rank = CombatRank.values()[index];
            CombatRankManager.RewardStatus rewardStatus = manager.getRewardStatus(data, rank);
            ItemStack item = switch (rewardStatus) {
                default -> throw new MatchException(null, null);
                case CombatRankManager.RewardStatus.CLAIMED -> new ItemStack((ItemConvertible)Items.LIME_STAINED_GLASS_PANE);
                case CombatRankManager.RewardStatus.CLAIMABLE -> new ItemStack((ItemConvertible)Items.CHEST);
                case CombatRankManager.RewardStatus.LOCKED -> new ItemStack((ItemConvertible)Items.GRAY_STAINED_GLASS_PANE);
                case CombatRankManager.RewardStatus.UNAVAILABLE -> new ItemStack((ItemConvertible)Items.RED_STAINED_GLASS_PANE);
            };
            String status = switch (rewardStatus) {
                default -> throw new MatchException(null, null);
                case CombatRankManager.RewardStatus.CLAIMED -> "Claimed";
                case CombatRankManager.RewardStatus.CLAIMABLE -> "Claimable";
                case CombatRankManager.RewardStatus.LOCKED -> "Locked";
                case CombatRankManager.RewardStatus.UNAVAILABLE -> "Unavailable";
            };
            Formatting statusColor = switch (rewardStatus) {
                default -> throw new MatchException(null, null);
                case CombatRankManager.RewardStatus.CLAIMED -> Formatting.GREEN;
                case CombatRankManager.RewardStatus.CLAIMABLE -> Formatting.GOLD;
                case CombatRankManager.RewardStatus.LOCKED -> Formatting.GRAY;
                case CombatRankManager.RewardStatus.UNAVAILABLE -> Formatting.RED;
            };
            ArrayList<Text> lore = new ArrayList<Text>();
            lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Min ELO: " + String.valueOf(Formatting.WHITE) + config.getMinimumEloForRank(rank))));
            lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Reward: " + String.valueOf(Formatting.WHITE) + config.getRewardForRank(rank) + " CobbleDollars")));
            lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Items: " + String.valueOf(Formatting.WHITE) + this.summarizeItemRewards(config, rank))));
            lore.add(Text.literal((String)(String.valueOf(statusColor) + "Status: " + status)));
            item.set(DataComponentTypes.CUSTOM_NAME, manager.getDisplayRankComponent(rank));
            item.set(DataComponentTypes.LORE, new LoreComponent(lore));
            menu.setStackInSlot(RANK_SLOTS[index], menu.getRevision(), item);
        }
    }

    private void fillClaimButton(CombatRewardMenu menu, CombatRankPlayerData data, CombatRankConfig config) {
        CombatRankManager manager = CombatRankManager.INSTANCE;
        long pendingRewards = 0L;
        int pendingItems = 0;
        int pendingRanks = 0;
        for (CombatRank rank : CombatRank.values()) {
            if (manager.getRewardStatus(data, rank) != CombatRankManager.RewardStatus.CLAIMABLE) continue;
            ++pendingRanks;
            pendingRewards += config.getRewardForRank(rank);
            pendingItems += config.getRewardItemsForRank(rank).stream().mapToInt(rewardItem -> Math.max(0, rewardItem.count())).sum();
        }
        ItemStack claimButton = new ItemStack((ItemConvertible)(pendingRanks > 0 ? Items.EMERALD : Items.BARRIER));
        ArrayList<Text> lore = new ArrayList<Text>();
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Claimable ranks: " + String.valueOf(Formatting.WHITE) + pendingRanks)));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Total reward: " + String.valueOf(Formatting.WHITE) + pendingRewards + " CobbleDollars")));
        lore.add(Text.literal((String)(String.valueOf(Formatting.YELLOW) + "Total items: " + String.valueOf(Formatting.WHITE) + pendingItems + " item(s)")));
        lore.add(Text.literal((String)(pendingRanks > 0 ? String.valueOf(Formatting.GREEN) + "Click to claim now" : String.valueOf(Formatting.GRAY) + "No rewards available")));
        claimButton.set(DataComponentTypes.CUSTOM_NAME, Text.literal((String)(String.valueOf(Formatting.GOLD) + "Claim Available Rewards")));
        claimButton.set(DataComponentTypes.LORE, new LoreComponent(lore));
        menu.setStackInSlot(22, menu.getRevision(), claimButton);
    }

    public void onMenuClick(CombatRewardMenu menu, int slotId, int button, SlotActionType clickType, PlayerEntity playerEntity) {
        if (!(playerEntity instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity serverPlayer = (ServerPlayerEntity)playerEntity;
        if (slotId != 22) {
            return;
        }
        CombatRankManager.ClaimRewardsResult result = CombatRankManager.INSTANCE.claimAvailableRewards(serverPlayer);
        if (result.claimedRanks() > 0) {
            serverPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GREEN) + "Claimed " + result.claimedRanks() + " rank reward(s), +" + result.totalReward() + " CobbleDollars, +" + result.totalItems() + " item(s)")), false);
        } else {
            serverPlayer.sendMessage((Text)Text.literal((String)(String.valueOf(Formatting.GRAY) + "No reward available to claim.")), false);
        }
        this.refresh(menu);
    }

    private String summarizeItemRewards(CombatRankConfig config, CombatRank rank) {
        ArrayList items = new ArrayList();
        config.getRewardItemsForRank(rank).forEach(reward -> items.add(reward.itemId() + " x" + reward.count()));
        if (items.isEmpty()) {
            return "None";
        }
        return String.join((CharSequence)", ", items);
    }
}

