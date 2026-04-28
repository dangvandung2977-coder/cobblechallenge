package com.yourname.cobbleshopplus.economy;

import com.yourname.cobbleshopplus.config.ConfigManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.ScoreAccess;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class CobbleDollarsEconomyBridge implements EconomyBridge {
    private static final List<String> OBJECTIVE_NAMES = List.of("cobbledollars", "CobbleDollars", "cobble_dollars", "pokedollars");

    @Override
    public String name() {
        return "COBBLEDOLLARS";
    }

    @Override
    public boolean available() {
        return FabricLoader.getInstance().isModLoaded("cobbledollars");
    }

    @Override
    public long getBalance(ServerPlayerEntity player) {
        ScoreboardObjective objective = objective(player, false);
        if (objective == null) {
            return 0;
        }
        ReadableScoreboardScore score = player.getScoreboard().getScore(player, objective);
        return score == null ? 0 : score.getScore();
    }

    @Override
    public boolean withdraw(ServerPlayerEntity player, long amount) {
        if (amount < 0 || amount > Integer.MAX_VALUE) {
            return false;
        }
        ScoreboardObjective objective = objective(player, true);
        if (objective == null || getBalance(player) < amount) {
            return false;
        }
        ScoreAccess score = player.getScoreboard().getOrCreateScore(player, objective);
        score.setScore((int) Math.max(0, score.getScore() - amount));
        return true;
    }

    @Override
    public boolean deposit(ServerPlayerEntity player, long amount) {
        if (amount < 0 || amount > Integer.MAX_VALUE) {
            return false;
        }
        ScoreboardObjective objective = objective(player, true);
        if (objective == null) {
            return false;
        }
        ScoreAccess score = player.getScoreboard().getOrCreateScore(player, objective);
        long next = Math.min(Integer.MAX_VALUE, (long) score.getScore() + amount);
        score.setScore((int) next);
        return true;
    }

    @Override
    public String format(long amount) {
        String value = ConfigManager.config().economy.formatWithCommas
                ? NumberFormat.getIntegerInstance(Locale.US).format(amount)
                : Long.toString(amount);
        return ConfigManager.config().economy.currencySymbol + value;
    }

    private ScoreboardObjective objective(ServerPlayerEntity player, boolean create) {
        Scoreboard scoreboard = player.getScoreboard();
        for (String name : OBJECTIVE_NAMES) {
            ScoreboardObjective objective = scoreboard.getNullableObjective(name);
            if (objective != null) {
                return objective;
            }
        }
        if (!create || !available()) {
            return null;
        }
        // CobbleDollars commonly exposes balances through a scoreboard objective.
        // If a future release moves to a formal API, only this adapter should change.
        return scoreboard.addObjective("cobbledollars", ScoreboardCriterion.DUMMY, Text.literal("CobbleDollars"), ScoreboardCriterion.RenderType.INTEGER, true, null);
    }
}
