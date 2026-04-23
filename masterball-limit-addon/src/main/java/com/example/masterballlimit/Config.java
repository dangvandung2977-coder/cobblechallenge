package com.example.masterballlimit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public int limit = 3;
    public boolean countAncientOriginBall = false;
    public boolean refundBlockedBall = true;
    public String limitReachedMessage = "§cBạn đã dùng hết {limit} lần Master Ball.";
    public String captureProgressMessage = "§eMaster Ball đã dùng: §f{used}/{limit}";

    public static Config load(Path path) {
        try {
            Files.createDirectories(path.getParent());
            if (Files.notExists(path)) {
                Config config = new Config();
                config.save(path);
                return config;
            }

            try (Reader reader = Files.newBufferedReader(path)) {
                Config config = GSON.fromJson(reader, Config.class);
                if (config == null) {
                    config = new Config();
                }
                config.save(path);
                return config;
            }
        } catch (IOException ex) {
            MasterBallLimitMod.LOGGER.error("Không load được config {}", path, ex);
            return new Config();
        }
    }

    public void save(Path path) {
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException ex) {
            MasterBallLimitMod.LOGGER.error("Không save được config {}", path, ex);
        }
    }
}
