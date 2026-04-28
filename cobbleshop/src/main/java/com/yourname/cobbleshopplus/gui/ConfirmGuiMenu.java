package com.yourname.cobbleshopplus.gui;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class ConfirmGuiMenu extends GuiMenu {
    private final Runnable confirm;
    private final Runnable cancel;

    public ConfirmGuiMenu(ServerPlayerEntity player, Text title, Runnable confirm, Runnable cancel) {
        super(player, 3, title);
        this.confirm = confirm;
        this.cancel = cancel;
    }

    @Override
    public void build() {
        fill("minecraft:gray_stained_glass_pane");
        button(11, GuiItemBuilder.of("minecraft:lime_wool").name("Confirm", Formatting.GREEN).build(), ctx -> {
            player.closeHandledScreen();
            confirm.run();
        });
        button(15, GuiItemBuilder.of("minecraft:red_wool").name("Cancel", Formatting.RED).build(), ctx -> {
            player.closeHandledScreen();
            cancel.run();
        });
    }
}
