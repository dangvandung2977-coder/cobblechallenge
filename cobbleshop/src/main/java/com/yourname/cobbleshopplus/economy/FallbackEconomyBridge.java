package com.yourname.cobbleshopplus.economy;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.JsonUtil;
import net.minecraft.server.network.ServerPlayerEntity;

import java.io.IOException;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class FallbackEconomyBridge implements EconomyBridge {
    private final Path file = ConfigManager.dataDir().resolve("balances.json");
    private Store store = new Store();

    public FallbackEconomyBridge() {
        load();
    }

    @Override
    public String name() {
        return "FALLBACK_JSON";
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public synchronized long getBalance(ServerPlayerEntity player) {
        return balance(player.getUuid());
    }

    @Override
    public synchronized boolean withdraw(ServerPlayerEntity player, long amount) {
        if (amount < 0) {
            return false;
        }
        UUID uuid = player.getUuid();
        long balance = balance(uuid);
        if (balance < amount) {
            return false;
        }
        store.balances.put(uuid.toString(), balance - amount);
        save();
        return true;
    }

    @Override
    public synchronized boolean deposit(ServerPlayerEntity player, long amount) {
        if (amount < 0) {
            return false;
        }
        UUID uuid = player.getUuid();
        store.balances.put(uuid.toString(), balance(uuid) + amount);
        save();
        return true;
    }

    @Override
    public String format(long amount) {
        String value = ConfigManager.config().economy.formatWithCommas
                ? NumberFormat.getIntegerInstance(Locale.US).format(amount)
                : Long.toString(amount);
        return ConfigManager.config().economy.currencySymbol + value;
    }

    private long balance(UUID uuid) {
        return store.balances.computeIfAbsent(uuid.toString(), ignored -> ConfigManager.config().economy.fallbackEconomy.startingBalance);
    }

    private void load() {
        try {
            store = JsonUtil.readOrDefault(file, Store.class, new Store());
            if (store.balances == null) {
                store.balances = new LinkedHashMap<>();
            }
        } catch (IOException exception) {
            store = new Store();
            exception.printStackTrace();
        }
    }

    private void save() {
        try {
            JsonUtil.write(file, store);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    public static class Store {
        public Map<String, Long> balances = new LinkedHashMap<>();
    }
}
