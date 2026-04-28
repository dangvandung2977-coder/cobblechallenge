package com.yourname.cobbleshopplus.crates;

public enum RewardType {
    ITEM,
    MONEY,
    POKEMON,
    COMMAND,
    KEY,
    BUNDLE;

    public static RewardType from(String raw) {
        if (raw == null) {
            return ITEM;
        }
        try {
            return RewardType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return ITEM;
        }
    }
}
