package com.yourname.cobbleshopplus.rewards;

import com.yourname.cobbleshopplus.core.InventoryUtil;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.RewardResult;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public final class ItemRewardHandler {
    private ItemRewardHandler() {
    }

    public static RewardResult give(ServerPlayerEntity player, CrateReward reward) {
        ItemStack stack = ItemIdUtil.stack(reward.item, Math.max(1, reward.amount));
        if (stack.isEmpty()) {
            return RewardResult.fail("Invalid item reward: " + reward.item);
        }
        if (!InventoryUtil.give(player, stack)) {
            return RewardResult.fail("Inventory full");
        }
        return RewardResult.ok(stack.getCount() + "x " + TextUtil.humanizeId(reward.item), reward);
    }
}
