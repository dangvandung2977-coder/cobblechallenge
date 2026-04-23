/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.rank;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankConfig;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRankPlayerData;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;

public class CombatRankStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Map<UUID, CombatRankPlayerData> playersById = new LinkedHashMap<UUID, CombatRankPlayerData>();

    public CombatRankPlayerData getOrCreate(UUID playerId, CombatRankConfig config) {
        return this.playersById.computeIfAbsent(playerId, ignored -> {
            CombatRank startingRank = config.resolveRank(config.getDefaultElo());
            return new CombatRankPlayerData(playerId.toString(), config.getDefaultElo(), startingRank);
        });
    }

    public Map<UUID, CombatRankPlayerData> entries() {
        return this.playersById;
    }

    public void save(Path path, Logger logger) {
        try {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            SerializedStorage serializedStorage = new SerializedStorage();
            for (Map.Entry<UUID, CombatRankPlayerData> entry : this.playersById.entrySet()) {
                CombatRankPlayerData playerData = entry.getValue();
                playerData.setUuid(entry.getKey().toString());
                serializedStorage.players.put(entry.getKey().toString(), playerData);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8, new OpenOption[0]);){
                GSON.toJson(serializedStorage, (Appendable)writer);
            }
        }
        catch (Exception exception) {
            logger.error("Failed to save Combat Rank data to {}", path, exception);
        }
    }

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public static CombatRankStorage load(Path path, Logger logger, CombatRankConfig config) {
        CombatRankStorage storage = new CombatRankStorage();
        if (Files.notExists(path, new LinkOption[0])) {
            return storage;
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);){
            SerializedStorage serializedStorage222 = (SerializedStorage)GSON.fromJson((Reader)reader, SerializedStorage.class);
            if (serializedStorage222 == null || serializedStorage222.players == null) {
                CombatRankStorage combatRankStorage = storage;
                return combatRankStorage;
            }
            for (Map.Entry<String, CombatRankPlayerData> entry : serializedStorage222.players.entrySet()) {
                try {
                    UUID playerId = UUID.fromString(entry.getKey());
                    CombatRankPlayerData playerData = entry.getValue();
                    if (playerData == null) continue;
                    playerData.setUuid(playerId.toString());
                    playerData.initializeModes(config.getDefaultElo(), config.resolveRank(config.getDefaultElo()));
                    storage.playersById.put(playerId, playerData);
                }
                catch (IllegalArgumentException ignored) {
                    logger.warn("Skipping invalid UUID in Combat Rank data: {}", entry.getKey());
                }
            }
        }
        catch (Exception exception) {
            logger.error("Failed to load Combat Rank data from {}", path, exception);
        }
        Iterator<Map.Entry<UUID, CombatRankPlayerData>> iterator = storage.playersById.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, CombatRankPlayerData> entry = iterator.next();
            CombatRankPlayerData playerData = entry.getValue();
            CombatRank resolvedRank = config.resolveRank(playerData.getElo());
            playerData.setCurrentRank(resolvedRank);
            if (playerData.getHighestRankEnum().ordinal() >= resolvedRank.ordinal()) continue;
            playerData.setHighestRank(resolvedRank);
        }
        return storage;
    }

    private static final class SerializedStorage {
        private Map<String, CombatRankPlayerData> players = new LinkedHashMap<String, CombatRankPlayerData>();

        private SerializedStorage() {
        }
    }
}

