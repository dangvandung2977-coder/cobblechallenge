package com.yourname.cobbleshopplus.gui;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public abstract class PagedGuiMenu extends GuiMenu {
    protected int page;

    protected PagedGuiMenu(ServerPlayerEntity player, int rows, Text title, int page) {
        super(player, rows, title);
        this.page = Math.max(0, page);
    }

    protected void pagingButtons(boolean hasPrevious, boolean hasNext) {
        if (hasPrevious) {
            button(rows * 9 - 9, GuiItemBuilder.of("minecraft:arrow").name("Previous Page", Formatting.YELLOW).build(), ctx -> {
                page--;
                refresh();
            });
        }
        if (hasNext) {
            button(rows * 9 - 1, GuiItemBuilder.of("minecraft:arrow").name("Next Page", Formatting.YELLOW).build(), ctx -> {
                page++;
                refresh();
            });
        }
    }
}
