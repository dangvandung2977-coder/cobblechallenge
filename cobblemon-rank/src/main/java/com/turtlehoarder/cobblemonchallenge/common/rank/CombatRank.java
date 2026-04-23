/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

import java.util.Locale;
import net.minecraft.util.Formatting;

public enum CombatRank {
    BRONZE("Bronze", Formatting.GOLD),
    SILVER("Silver", Formatting.GRAY),
    GOLD("Gold", Formatting.YELLOW),
    PLATINUM("Platinum", Formatting.BLUE),
    DIAMOND("Diamond", Formatting.AQUA),
    MASTER("Master", Formatting.DARK_RED),
    LEGEND("Legend", Formatting.LIGHT_PURPLE);

    private final String displayName;
    private final Formatting color;

    private CombatRank(String displayName, Formatting color) {
        this.displayName = displayName;
        this.color = color;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public Formatting getColor() {
        return this.color;
    }

    public CombatRank next() {
        int nextOrdinal = this.ordinal() + 1;
        if (nextOrdinal >= CombatRank.values().length) {
            return null;
        }
        return CombatRank.values()[nextOrdinal];
    }

    public static CombatRank fromString(String rawValue) {
        if (rawValue == null) {
            return BRONZE;
        }
        try {
            return CombatRank.valueOf(rawValue.trim().toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException ignored) {
            return BRONZE;
        }
    }
}

