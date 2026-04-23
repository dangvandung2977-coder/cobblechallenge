package com.example.masterballlimit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class UsageStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Type FILE_TYPE = new TypeToken<PlayerUsageFile>() {}.getType();

    private final Path path;
    private final Map<UUID, Integer> usage = new HashMap<>();

    public UsageStore(Path path) {
        this.path = path;
    }

    public synchronized void load() {
        usage.clear();
        try {
            Files.createDirectories(path.getParent());
            if (Files.notExists(path)) {
                save();
                return;
            }

            try (Reader reader = Files.newBufferedReader(path)) {
                PlayerUsageFile file = GSON.fromJson(reader, FILE_TYPE);
                if (file == null || file.usage == null) {
                    return;
                }

                for (Map.Entry<String, Integer> entry : file.usage.entrySet()) {
                    try {
                        usage.put(UUID.fromString(entry.getKey()), Math.max(0, entry.getValue() == null ? 0 : entry.getValue()));
                    } catch (IllegalArgumentException ignored) {
                        MasterBallLimitMod.LOGGER.warn("Bỏ qua UUID không hợp lệ trong players.json: {}", entry.getKey());
                    }
                }
            }
        } catch (IOException ex) {
            MasterBallLimitMod.LOGGER.error("Không load được players.json {}", path, ex);
        }
    }

    public synchronized void save() {
        try {
            Files.createDirectories(path.getParent());
            PlayerUsageFile file = new PlayerUsageFile();
            for (Map.Entry<UUID, Integer> entry : usage.entrySet()) {
                file.usage.put(entry.getKey().toString(), entry.getValue());
            }

            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(file, FILE_TYPE, writer);
            }
        } catch (IOException ex) {
            MasterBallLimitMod.LOGGER.error("Không save được players.json {}", path, ex);
        }
    }

    public synchronized int get(UUID uuid) {
        return usage.getOrDefault(uuid, 0);
    }

    public synchronized int increment(UUID uuid) {
        int next = get(uuid) + 1;
        usage.put(uuid, next);
        return next;
    }

    public synchronized void set(UUID uuid, int value) {
        usage.put(uuid, Math.max(0, value));
    }

    public synchronized void reset(UUID uuid) {
        usage.remove(uuid);
    }

    private static final class PlayerUsageFile {
        private final Map<String, Integer> usage = new HashMap<>();
    }
}
