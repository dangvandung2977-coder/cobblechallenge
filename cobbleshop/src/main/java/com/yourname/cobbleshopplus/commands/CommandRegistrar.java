package com.yourname.cobbleshopplus.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.ServerCommandSource;

public final class CommandRegistrar {
    private CommandRegistrar() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerAll(dispatcher));
    }

    private static void registerAll(CommandDispatcher<ServerCommandSource> dispatcher) {
        ShopCommand.register(dispatcher, "shop");
        ShopCommand.register(dispatcher, "cshop");
        ShopCommand.register(dispatcher, "pokeshop");
        PokeCrateCommand.register(dispatcher, "pokecrate");
        PokeCrateCommand.register(dispatcher, "crate");
        PokeCrateCommand.register(dispatcher, "pcrate");
    }
}
