package com.yourname.cobbleshopplus.gui;

import net.minecraft.item.ItemStack;

public record GuiButton(ItemStack icon, ClickAction action) {
    @FunctionalInterface
    public interface ClickAction {
        void click(GuiClickContext context);
    }
}
