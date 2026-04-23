/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.economy;

import com.mojang.brigadier.CommandDispatcher;
import com.turtlehoarder.cobblemonchallenge.common.economy.EconomyService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public class CobbleDollarsEconomyService
implements EconomyService {
    @Override
    public boolean reward(MinecraftServer server, ServerPlayerEntity player, long amount, String commandTemplate) {
        if (amount <= 0L || commandTemplate == null || commandTemplate.isBlank()) {
            return false;
        }
        try {
            CommandDispatcher dispatcher;
            int result;
            String command = commandTemplate.replace("%player%", player.getGameProfile().getName()).replace("%uuid%", player.getUuid().toString()).replace("%amount%", String.valueOf(amount));
            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            return (result = (dispatcher = server.getCommandManager().getDispatcher()).execute(command, server.getCommandSource().withLevel(4).withSilent())) >= 0;
        }
        catch (Exception ignored) {
            return false;
        }
    }
}

