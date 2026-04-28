package com.yourname.cobbleshopplus.crates;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.JsonUtil;
import net.minecraft.server.network.ServerPlayerEntity;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CrateStatsStorage {
    private static Store store = new Store();

    private CrateStatsStorage() {
    }

    public static void load() {
        Path file = ConfigManager.dataDir().resolve("player-crate-stats.json");
        try {
            store = JsonUtil.readOrDefault(file, Store.class, new Store());
            if (store.players == null) {
                store.players = new LinkedHashMap<>();
            }
        } catch (IOException exception) {
            store = new Store();
            exception.printStackTrace();
        }
    }

    public static synchronized Stats stats(ServerPlayerEntity player, String crateId) {
        return store.players
                .computeIfAbsent(player.getUuid().toString(), ignored -> new LinkedHashMap<>())
                .computeIfAbsent(crateId, ignored -> new Stats());
    }

    public static synchronized void record(ServerPlayerEntity player, String crateId, RewardResult result) {
        Stats stats = stats(player, crateId);
        stats.totalOpens++;
        stats.opensSinceRare++;
        stats.opensSinceShiny++;
        stats.lastReward = result.display();
        if (result.rare()) {
            stats.opensSinceRare = 0;
        }
        if (result.shiny()) {
            stats.opensSinceShiny = 0;
        }
        save();
    }

    public static synchronized String summary(ServerPlayerEntity player) {
        Map<String, Stats> stats = store.players.get(player.getUuid().toString());
        if (stats == null || stats.isEmpty()) {
            return "No crate stats yet.";
        }
        int total = stats.values().stream().mapToInt(value -> value.totalOpens).sum();
        return "Total opens: " + total + ", Crates tracked: " + stats.size();
    }

    private static void save() {
        try {
            JsonUtil.write(ConfigManager.dataDir().resolve("player-crate-stats.json"), store);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    public static class Store {
        public Map<String, Map<String, Stats>> players = new LinkedHashMap<>();
    }

    public static class Stats {
        public int totalOpens = 0;
        public int opensSinceRare = 0;
        public int opensSinceShiny = 0;
        public String lastReward = "";
    }
}
