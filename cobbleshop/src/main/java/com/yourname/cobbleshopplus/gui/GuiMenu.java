package com.yourname.cobbleshopplus.gui;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.HashMap;
import java.util.Map;

public abstract class GuiMenu {
    protected final ServerPlayerEntity player;
    protected final int rows;
    protected final Text title;
    protected final SimpleInventory inventory;
    protected final Map<Integer, GuiButton> buttons = new HashMap<>();
    private GuiScreenHandler handler;
    private boolean closed;

    protected GuiMenu(ServerPlayerEntity player, int rows, Text title) {
        this.player = player;
        this.rows = Math.max(1, Math.min(6, rows));
        this.title = title;
        this.inventory = new SimpleInventory(this.rows * 9);
    }

    public void open() {
        build();
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, ignored) -> new GuiScreenHandler(syncId, playerInventory, this),
                title
        ));
    }

    public abstract void build();

    public int rows() {
        return rows;
    }

    public SimpleInventory inventory() {
        return inventory;
    }

    public void attach(GuiScreenHandler handler) {
        this.handler = handler;
    }

    public void refresh() {
        inventory.clear();
        buttons.clear();
        build();
        sendUpdates();
    }

    protected void sendUpdates() {
        if (handler != null) {
            handler.sendContentUpdates();
        }
    }

    public boolean handleClick(GuiClickContext context) {
        GuiButton button = buttons.get(context.slot());
        if (button == null) {
            return false;
        }
        button.action().click(context);
        return true;
    }

    public void onClose(ServerPlayerEntity player) {
        closed = true;
    }

    public boolean isClosed() {
        return closed;
    }

    public boolean canInteractWithTopSlot(int slot) {
        return false;
    }

    public boolean canClickPlayerInventory() {
        return true;
    }

    protected void button(int slot, ItemStack stack, GuiButton.ClickAction action) {
        if (slot < 0 || slot >= inventory.size()) {
            return;
        }
        inventory.setStack(slot, stack);
        buttons.put(slot, new GuiButton(stack, action));
    }

    protected void icon(int slot, ItemStack stack) {
        if (slot >= 0 && slot < inventory.size()) {
            inventory.setStack(slot, stack);
        }
    }

    protected void fill(String itemId) {
        ItemStack filler = ItemIdUtil.stack(itemId, 1);
        if (filler.isEmpty()) {
            filler = GuiItemBuilder.of("minecraft:gray_stained_glass_pane").name(" ", Formatting.GRAY).build();
        } else {
            filler = GuiItemBuilder.of(filler).name(" ", Formatting.GRAY).build();
        }
        for (int i = 0; i < inventory.size(); i++) {
            inventory.setStack(i, filler.copy());
        }
    }

    protected ItemStack closeIcon() {
        return GuiItemBuilder.of(ConfigManager.config().shop.closeItem).name("Close", Formatting.RED).build();
    }

    protected ItemStack backIcon() {
        return GuiItemBuilder.of(ConfigManager.config().shop.backItem).name("Back", Formatting.YELLOW).build();
    }
}
