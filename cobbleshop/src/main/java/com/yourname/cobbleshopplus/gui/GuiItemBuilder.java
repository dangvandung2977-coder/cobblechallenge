package com.yourname.cobbleshopplus.gui;

import com.yourname.cobbleshopplus.core.ItemIdUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

public class GuiItemBuilder {
    private final ItemStack stack;
    private final List<Text> lore = new ArrayList<>();

    private GuiItemBuilder(ItemStack stack) {
        this.stack = stack;
    }

    public static GuiItemBuilder of(String itemId) {
        ItemStack stack = ItemIdUtil.stack(itemId, 1);
        if (stack.isEmpty()) {
            stack = new ItemStack(Items.PAPER);
        }
        return new GuiItemBuilder(stack);
    }

    public static GuiItemBuilder of(ItemStack stack) {
        return new GuiItemBuilder(stack.copy());
    }

    public GuiItemBuilder amount(int amount) {
        stack.setCount(Math.max(1, Math.min(stack.getMaxCount(), amount)));
        return this;
    }

    public GuiItemBuilder name(String name, Formatting formatting) {
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name).formatted(formatting));
        return this;
    }

    public GuiItemBuilder name(String name) {
        return name(name, Formatting.WHITE);
    }

    public GuiItemBuilder lore(String line) {
        lore.add(Text.literal(line).formatted(Formatting.GRAY));
        return this;
    }

    public GuiItemBuilder lore(String line, Formatting formatting) {
        lore.add(Text.literal(line).formatted(formatting));
        return this;
    }

    public GuiItemBuilder lore(List<String> lines) {
        for (String line : lines) {
            lore(line);
        }
        return this;
    }

    public ItemStack build() {
        if (!lore.isEmpty()) {
            stack.set(DataComponentTypes.LORE, new LoreComponent(lore));
        }
        return stack;
    }
}
