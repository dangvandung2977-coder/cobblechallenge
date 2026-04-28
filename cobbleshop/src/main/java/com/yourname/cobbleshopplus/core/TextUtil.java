package com.yourname.cobbleshopplus.core;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class TextUtil {
    private static final Formatting BRAND = Formatting.AQUA;

    private TextUtil() {
    }

    public static MutableText prefixed(String message) {
        return Text.literal("[CobbleShopPlus] ").formatted(BRAND)
                .append(Text.literal(message).formatted(Formatting.WHITE));
    }

    public static MutableText literal(String message) {
        return Text.literal(message);
    }

    public static void send(ServerPlayerEntity player, String message) {
        player.sendMessage(prefixed(message), false);
    }

    public static String humanizeId(String id) {
        String clean = id;
        int colon = clean.indexOf(':');
        if (colon >= 0) {
            clean = clean.substring(colon + 1);
        }
        clean = clean.replace('_', ' ').replace('-', ' ');
        StringBuilder builder = new StringBuilder(clean.length());
        boolean upper = true;
        for (char c : clean.toCharArray()) {
            if (upper && Character.isLetter(c)) {
                builder.append(Character.toUpperCase(c));
                upper = false;
            } else {
                builder.append(c);
            }
            if (c == ' ') {
                upper = true;
            }
        }
        return builder.toString();
    }
}
