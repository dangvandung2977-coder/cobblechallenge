package com.yourname.cobbleshopplus.crates;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.InventoryUtil;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import com.yourname.cobbleshopplus.core.JsonUtil;
import com.yourname.cobbleshopplus.gui.GuiItemBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Formatting;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class CrateKeyService {
    public Map<String, KeyDefinition> keys = new LinkedHashMap<>();
    private static Store store = new Store();

    public static void load() {
        Path file = ConfigManager.dataDir().resolve("player-keys.json");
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

    public static synchronized long get(ServerPlayerEntity player, String keyId) {
        KeyDefinition definition = ConfigManager.keys().keys.get(keyId);
        if (definition != null && !definition.virtual) {
            return countPhysical(player, keyId, definition);
        }
        return playerKeys(player.getUuid()).getOrDefault(keyId, 0L);
    }

    public static synchronized boolean add(ServerPlayerEntity player, String keyId, long amount) {
        if (amount <= 0) {
            return false;
        }
        KeyDefinition definition = ConfigManager.keys().keys.get(keyId);
        if (definition == null) {
            return false;
        }
        if (!definition.virtual) {
            for (int i = 0; i < amount; i++) {
                if (!InventoryUtil.give(player, physicalKey(keyId, definition))) {
                    return false;
                }
            }
            return true;
        }
        Map<String, Long> keys = playerKeys(player.getUuid());
        keys.put(keyId, keys.getOrDefault(keyId, 0L) + amount);
        save();
        return true;
    }

    public static synchronized boolean take(ServerPlayerEntity player, String keyId, long amount) {
        if (amount <= 0) {
            return false;
        }
        KeyDefinition definition = ConfigManager.keys().keys.get(keyId);
        if (definition == null) {
            return false;
        }
        if (!definition.virtual) {
            return takePhysical(player, keyId, definition, amount);
        }
        Map<String, Long> keys = playerKeys(player.getUuid());
        long current = keys.getOrDefault(keyId, 0L);
        if (current < amount) {
            return false;
        }
        keys.put(keyId, current - amount);
        save();
        return true;
    }

    public static synchronized boolean set(ServerPlayerEntity player, String keyId, long amount) {
        KeyDefinition definition = ConfigManager.keys().keys.get(keyId);
        if (definition == null || !definition.virtual || amount < 0) {
            return false;
        }
        playerKeys(player.getUuid()).put(keyId, amount);
        save();
        return true;
    }

    public static int giveAll(MinecraftServer server, String keyId, long amount) {
        int count = 0;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (add(player, keyId, amount)) {
                count++;
            }
        }
        return count;
    }

    public static ItemStack physicalKey(String keyId, KeyDefinition definition) {
        return GuiItemBuilder.of(definition.icon)
                .name(definition.displayName, Formatting.GOLD)
                .lore(ConfigManager.config().crates.physicalKeyTagPrefix + keyId, Formatting.DARK_GRAY)
                .lore("Crate key", Formatting.YELLOW)
                .build();
    }

    private static Map<String, Long> playerKeys(UUID uuid) {
        return store.players.computeIfAbsent(uuid.toString(), ignored -> new LinkedHashMap<>());
    }

    private static long countPhysical(ServerPlayerEntity player, String keyId, KeyDefinition definition) {
        long count = 0;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!stack.isEmpty() && ItemIdUtil.id(stack).equals(definition.icon)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static boolean takePhysical(ServerPlayerEntity player, String keyId, KeyDefinition definition, long amount) {
        if (countPhysical(player, keyId, definition) < amount) {
            return false;
        }
        long remaining = amount;
        for (int slot = 0; slot < player.getInventory().size() && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!stack.isEmpty() && ItemIdUtil.id(stack).equals(definition.icon)) {
                int take = (int) Math.min(stack.getCount(), remaining);
                stack.decrement(take);
                remaining -= take;
            }
        }
        return remaining == 0;
    }

    private static void save() {
        try {
            JsonUtil.write(ConfigManager.dataDir().resolve("player-keys.json"), store);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    public static class KeyFile {
        public Map<String, KeyDefinition> keys = new LinkedHashMap<>();
    }

    public static class KeyDefinition {
        public String displayName = "";
        public String icon = "minecraft:tripwire_hook";
        public boolean virtual = true;
    }

    public static class Store {
        public Map<String, Map<String, Long>> players = new LinkedHashMap<>();
    }
}
