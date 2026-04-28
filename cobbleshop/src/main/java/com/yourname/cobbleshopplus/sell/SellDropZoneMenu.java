package com.yourname.cobbleshopplus.sell;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.InventoryUtil;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.gui.GuiItemBuilder;
import com.yourname.cobbleshopplus.gui.GuiMenu;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

public class SellDropZoneMenu extends GuiMenu {
    private static final int DROP_ZONE_END = 45;
    private boolean handled;

    public SellDropZoneMenu(ServerPlayerEntity player) {
        super(player, 6, Text.literal("Sell Drop Zone"));
    }

    @Override
    public void build() {
        for (int slot = DROP_ZONE_END; slot < inventory.size(); slot++) {
            icon(slot, GuiItemBuilder.of(ConfigManager.config().shop.fillerItem).name(" ", Formatting.GRAY).build());
        }
        button(45, GuiItemBuilder.of("minecraft:red_wool").name("Cancel", Formatting.RED).build(), ctx -> {
            handled = true;
            returnAll(ctx.player());
            ctx.player().closeHandledScreen();
            TextUtil.send(ctx.player(), "Sale cancelled. Items returned.");
        });
        button(49, GuiItemBuilder.of("minecraft:lime_wool").name("Confirm Sell", Formatting.GREEN).build(), ctx -> confirm(ctx.player()));
        button(53, backIcon(), ctx -> {
            handled = true;
            returnAll(ctx.player());
            new SellMenu(ctx.player()).open();
        });
    }

    @Override
    public boolean canInteractWithTopSlot(int slot) {
        return slot >= 0 && slot < DROP_ZONE_END;
    }

    @Override
    public void onClose(ServerPlayerEntity player) {
        if (!handled) {
            returnAll(player);
        }
        super.onClose(player);
    }

    private void confirm(ServerPlayerEntity player) {
        List<ItemStack> sellable = new ArrayList<>();
        List<ItemStack> unsold = new ArrayList<>();
        for (int slot = 0; slot < DROP_ZONE_END; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack copy = stack.copy();
            if (ConfigManager.sellPrices().priceFor(copy, ConfigManager.config()) > 0) {
                sellable.add(copy);
            } else {
                unsold.add(copy);
            }
            inventory.setStack(slot, ItemStack.EMPTY);
        }
        if (sellable.isEmpty()) {
            for (ItemStack stack : unsold) {
                InventoryUtil.returnOrDrop(player, stack);
            }
            handled = true;
            player.closeHandledScreen();
            TextUtil.send(player, "This item cannot be sold.");
            return;
        }
        SellResult result = SellService.sellStacks(player, sellable);
        if (!result.success()) {
            for (ItemStack stack : sellable) {
                InventoryUtil.returnOrDrop(player, stack);
            }
        }
        for (ItemStack stack : unsold) {
            InventoryUtil.returnOrDrop(player, stack);
        }
        handled = true;
        player.closeHandledScreen();
        TextUtil.send(player, result.message());
    }

    private void returnAll(ServerPlayerEntity player) {
        for (int slot = 0; slot < DROP_ZONE_END; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (!stack.isEmpty()) {
                inventory.setStack(slot, ItemStack.EMPTY);
                InventoryUtil.returnOrDrop(player, stack);
            }
        }
    }
}
