package com.yourname.cobbleshopplus.core;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.Optional;

public final class ItemIdUtil {
    private ItemIdUtil() {
    }

    public static Optional<Item> item(String rawId) {
        Identifier id = Identifier.tryParse(rawId);
        if (id == null || !Registries.ITEM.containsId(id)) {
            return Optional.empty();
        }
        Item item = Registries.ITEM.get(id);
        if (item == Items.AIR && !"minecraft:air".equals(rawId)) {
            return Optional.empty();
        }
        return Optional.of(item);
    }

    public static ItemStack stack(String rawId, int amount) {
        return item(rawId).map(item -> new ItemStack(item, Math.max(1, amount))).orElse(ItemStack.EMPTY);
    }

    public static String id(ItemStack stack) {
        if (stack.isEmpty()) {
            return "minecraft:air";
        }
        return Registries.ITEM.getId(stack.getItem()).toString();
    }

    public static boolean exists(String rawId) {
        return item(rawId).isPresent();
    }
}
