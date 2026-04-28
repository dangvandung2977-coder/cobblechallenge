package com.yourname.cobbleshopplus.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.yourname.cobbleshopplus.core.PermissionUtil;
import com.yourname.cobbleshopplus.crates.CrateService;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.ServerCommandSource;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class PokeCrateCommand {
    private PokeCrateCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, String rootName) {
        dispatcher.register(literal(rootName)
                .requires(source -> PermissionUtil.player(source, "pokecrate.use"))
                .executes(context -> {
                    CrateService.openMain(context.getSource().getPlayer());
                    return 1;
                })
                .then(literal("preview")
                        .requires(source -> PermissionUtil.player(source, "pokecrate.preview"))
                        .then(argument("crateId", StringArgumentType.word())
                                .executes(context -> {
                                    CrateService.preview(context.getSource().getPlayer(), StringArgumentType.getString(context, "crateId"));
                                    return 1;
                                })))
                .then(literal("reload")
                        .requires(source -> PermissionUtil.admin(source, "pokecrate.reload"))
                        .executes(context -> CrateAdminCommands.reload(context.getSource())))
                .then(literal("key")
                        .then(literal("give")
                                .requires(source -> PermissionUtil.admin(source, "pokecrate.key.give"))
                                .then(argument("player", EntityArgumentType.player())
                                        .then(argument("crateId", StringArgumentType.word())
                                                .then(argument("amount", LongArgumentType.longArg(1))
                                                        .executes(context -> CrateAdminCommands.giveKey(context.getSource(), EntityArgumentType.getPlayer(context, "player"), StringArgumentType.getString(context, "crateId"), LongArgumentType.getLong(context, "amount")))))))
                        .then(literal("giveall")
                                .requires(source -> PermissionUtil.admin(source, "pokecrate.key.give"))
                                .then(argument("crateId", StringArgumentType.word())
                                        .then(argument("amount", LongArgumentType.longArg(1))
                                                .executes(context -> CrateAdminCommands.giveAll(context.getSource(), StringArgumentType.getString(context, "crateId"), LongArgumentType.getLong(context, "amount"))))))
                        .then(literal("take")
                                .requires(source -> PermissionUtil.admin(source, "pokecrate.key.take"))
                                .then(argument("player", EntityArgumentType.player())
                                        .then(argument("crateId", StringArgumentType.word())
                                                .then(argument("amount", LongArgumentType.longArg(1))
                                                        .executes(context -> CrateAdminCommands.takeKey(context.getSource(), EntityArgumentType.getPlayer(context, "player"), StringArgumentType.getString(context, "crateId"), LongArgumentType.getLong(context, "amount")))))))
                        .then(literal("set")
                                .requires(source -> PermissionUtil.admin(source, "pokecrate.key.set"))
                                .then(argument("player", EntityArgumentType.player())
                                        .then(argument("crateId", StringArgumentType.word())
                                                .then(argument("amount", LongArgumentType.longArg(0))
                                                        .executes(context -> CrateAdminCommands.setKey(context.getSource(), EntityArgumentType.getPlayer(context, "player"), StringArgumentType.getString(context, "crateId"), LongArgumentType.getLong(context, "amount"))))))))
                .then(literal("roll")
                        .requires(source -> PermissionUtil.admin(source, "pokecrate.roll"))
                        .then(argument("player", EntityArgumentType.player())
                                .then(argument("crateId", StringArgumentType.word())
                                        .executes(context -> {
                                            CrateService.adminRoll(EntityArgumentType.getPlayer(context, "player"), StringArgumentType.getString(context, "crateId"));
                                            return 1;
                                        }))))
                .then(literal("stats")
                        .requires(source -> PermissionUtil.admin(source, "pokecrate.stats"))
                        .then(argument("player", EntityArgumentType.player())
                                .executes(context -> CrateAdminCommands.stats(context.getSource(), EntityArgumentType.getPlayer(context, "player")))))
                .then(literal("debug")
                        .requires(source -> PermissionUtil.admin(source, "pokecrate.admin"))
                        .executes(context -> CrateAdminCommands.debug(context.getSource()))));
    }
}
