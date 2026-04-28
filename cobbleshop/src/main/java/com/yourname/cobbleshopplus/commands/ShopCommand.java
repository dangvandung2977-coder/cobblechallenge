package com.yourname.cobbleshopplus.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.config.LoadReport;
import com.yourname.cobbleshopplus.core.PermissionUtil;
import com.yourname.cobbleshopplus.core.TextUtil;
import com.yourname.cobbleshopplus.economy.EconomyService;
import com.yourname.cobbleshopplus.shop.ShopReloadService;
import com.yourname.cobbleshopplus.shop.ShopService;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class ShopCommand {
    private ShopCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, String rootName) {
        dispatcher.register(literal(rootName)
                .requires(source -> PermissionUtil.player(source, "cobbleshop.use"))
                .executes(context -> {
                    ShopService.openMain(context.getSource().getPlayer());
                    return 1;
                })
                .then(literal("sell")
                        .requires(source -> PermissionUtil.player(source, "cobbleshop.sell"))
                        .executes(context -> {
                            ShopService.openSell(context.getSource().getPlayer());
                            return 1;
                        }))
                .then(literal("reload")
                        .requires(source -> PermissionUtil.admin(source, "cobbleshop.reload"))
                        .executes(context -> ShopAdminCommands.reload(context.getSource())))
                .then(literal("open")
                        .requires(source -> PermissionUtil.admin(source, "cobbleshop.open.other"))
                        .then(argument("player", EntityArgumentType.player())
                                .executes(context -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                    ShopService.openMain(target);
                                    context.getSource().sendFeedback(() -> TextUtil.prefixed("Opened shop for " + target.getName().getString() + "."), false);
                                    return 1;
                                })
                                .then(argument("category", StringArgumentType.word())
                                        .executes(context -> {
                                            ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                            ShopService.openCategory(target, StringArgumentType.getString(context, "category"));
                                            return 1;
                                        }))))
                .then(literal("price")
                        .requires(source -> PermissionUtil.admin(source, "cobbleshop.price.edit"))
                        .then(literal("set")
                                .then(argument("itemId", StringArgumentType.word())
                                        .then(argument("buyPrice", LongArgumentType.longArg(0))
                                                .then(argument("sellPrice", LongArgumentType.longArg(0))
                                                        .executes(context -> {
                                                            String itemId = StringArgumentType.getString(context, "itemId");
                                                            long buy = LongArgumentType.getLong(context, "buyPrice");
                                                            long sell = LongArgumentType.getLong(context, "sellPrice");
                                                            boolean touched = ConfigManager.setPrice(itemId, buy, sell);
                                                            context.getSource().sendFeedback(() -> TextUtil.prefixed("Price updated for " + itemId + (touched ? " and matching category entries." : ".")), false);
                                                            return 1;
                                                        })))))
                        .then(literal("remove")
                                .then(argument("itemId", StringArgumentType.word())
                                        .executes(context -> {
                                            String itemId = StringArgumentType.getString(context, "itemId");
                                            ConfigManager.removePrice(itemId);
                                            context.getSource().sendFeedback(() -> TextUtil.prefixed("Removed sell price for " + itemId + "."), false);
                                            return 1;
                                        }))))
                .then(literal("debug")
                        .requires(source -> PermissionUtil.admin(source, "cobbleshop.admin"))
                        .executes(context -> {
                            LoadReport report = ConfigManager.lastReport();
                            context.getSource().sendFeedback(() -> TextUtil.prefixed("Shop: " + report.shopSummary() + ", Sell prices: " + report.sellPrices + ", Economy: " + EconomyService.bridge().name()), false);
                            return 1;
                        }))
                .then(argument("category", StringArgumentType.word())
                        .executes(context -> {
                            ShopService.openCategory(context.getSource().getPlayer(), StringArgumentType.getString(context, "category"));
                            return 1;
                        })));
    }
}
