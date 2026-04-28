package com.yourname.cobbleshopplus.crates;

public record RewardResult(boolean success, String display, String rarity, boolean broadcast, boolean shiny, boolean rare) {
    public static RewardResult ok(String display, CrateReward reward) {
        return new RewardResult(true, display, reward.rarity, reward.broadcast, reward.isShinyLike(), reward.isRareLike());
    }

    public static RewardResult fail(String display) {
        return new RewardResult(false, display, "failed", false, false, false);
    }
}
