package com.yourname.cobbleshopplus.core;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

public final class InventoryUtil {
    private InventoryUtil() {
    }

    public static boolean canInsert(ServerPlayerEntity player, ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        int remaining = stack.getCount();
        PlayerInventory inventory = player.getInventory();
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack existing = inventory.getStack(i);
            if (existing.isEmpty()) {
                remaining -= Math.min(stack.getMaxCount(), remaining);
            } else if (ItemStack.areItemsAndComponentsEqual(existing, stack)) {
                remaining -= Math.min(existing.getMaxCount() - existing.getCount(), remaining);
            }
            if (remaining <= 0) {
                return true;
            }
        }
        return false;
    }

    public static boolean give(ServerPlayerEntity player, ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        if (!canInsert(player, stack)) {
            return false;
        }
        ItemStack copy = stack.copy();
        return player.getInventory().insertStack(copy) && copy.isEmpty();
    }

    public static void returnOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }
}
