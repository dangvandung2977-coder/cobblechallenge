package com.example.masterballlimit;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.events.Cancelable;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokeball.ThrownPokeballHitEvent;
import com.cobblemon.mod.common.api.events.pokemon.PokemonCapturedEvent;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.Consumer;

public final class MasterBallLimitMod implements ModInitializer {
    public static final String MOD_ID = "masterballlimit";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final Path BASE_DIR = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
    private static final Path CONFIG_PATH = BASE_DIR.resolve("config.json");
    private static final Path PLAYERS_PATH = BASE_DIR.resolve("players.json");

    private static final Method CANCEL_METHOD = findCancelMethod();

    private static Config config;
    private static UsageStore usageStore;

    @Override
    public void onInitialize() {
        config = Config.load(CONFIG_PATH);
        usageStore = new UsageStore(PLAYERS_PATH);
        usageStore.load();

        registerLifecycle();
        registerCobblemonEvents();
        registerCommands();

        LOGGER.info("Master Ball Limit addon loaded. Limit mặc định: {}", config.limit);
    }

    private static void registerLifecycle() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            config = Config.load(CONFIG_PATH);
            usageStore.load();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> usageStore.save());
    }

    private static void registerCobblemonEvents() {
        CobblemonEvents.THROWN_POKEBALL_HIT.subscribe(
            Priority.HIGHEST,
            (Consumer<ThrownPokeballHitEvent>) MasterBallLimitMod::handleThrownBall
        );
        CobblemonEvents.POKEMON_CAPTURED.subscribe((Consumer<PokemonCapturedEvent>) MasterBallLimitMod::handleCaptured);
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(
                Commands.literal("masterballlimit")
                    .then(Commands.literal("check")
                        .executes(context -> checkSelf(context.getSource()))
                        .then(Commands.argument("player", EntityArgument.player())
                            .requires(source -> source.hasPermission(2))
                            .executes(context -> checkOther(
                                context.getSource(),
                                EntityArgument.getPlayer(context, "player")
                            ))
                        )
                    )
                    .then(Commands.literal("reset")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                            .executes(context -> resetPlayer(
                                context.getSource(),
                                EntityArgument.getPlayer(context, "player")
                            ))
                        )
                    )
                    .then(Commands.literal("set")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                            .then(Commands.argument("value", IntegerArgumentType.integer(0))
                                .executes(context -> setPlayer(
                                    context.getSource(),
                                    EntityArgument.getPlayer(context, "player"),
                                    IntegerArgumentType.getInteger(context, "value")
                                ))
                            )
                        )
                    )
                    .then(Commands.literal("reload")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> reloadConfig(context.getSource()))
                    )
            )
        );
    }

    private static void handleThrownBall(ThrownPokeballHitEvent event) {
        if (!CobblemonHook.isTrackedBall(event.getPokeBall(), config)) {
            return;
        }

        if (!(event.getPokeBall().getOwner() instanceof ServerPlayer player)) {
            return;
        }

        int used = usageStore.get(player.getUUID());
        if (used < config.limit) {
            return;
        }

        reflectCancel(event);

        if (config.refundBlockedBall) {
            ItemStack refund = event.getPokeBall().getPokeBall().stack(1);
            boolean added = player.getInventory().add(refund);
            if (!added) {
                player.drop(refund, false);
            }
        }

        event.getPokeBall().discard();
        sendPlayerMessage(player, applyPlaceholders(config.limitReachedMessage, used, config.limit));
    }

    private static void handleCaptured(PokemonCapturedEvent event) {
        if (!CobblemonHook.isTrackedBall(event.getPokeBallEntity(), config)) {
            return;
        }

        UUID uuid = event.getPlayer().getUUID();
        int next = usageStore.increment(uuid);
        usageStore.save();
        sendPlayerMessage(event.getPlayer(), applyPlaceholders(config.captureProgressMessage, next, config.limit));
    }

    private static int checkSelf(CommandSourceStack source) {
        ServerPlayer player;
        try {
            player = source.getPlayerOrException();
        } catch (CommandSyntaxException ex) {
            source.sendFailure(Component.literal("Lệnh này chỉ dùng cho người chơi."));
            return 0;
        }
        int used = usageStore.get(player.getUUID());
        source.sendSuccess(() -> Component.literal("Master Ball của bạn: " + used + "/" + config.limit), false);
        return 1;
    }

    private static int checkOther(CommandSourceStack source, ServerPlayer target) {
        int used = usageStore.get(target.getUUID());
        source.sendSuccess(() -> Component.literal(target.getScoreboardName() + ": " + used + "/" + config.limit), true);
        return 1;
    }

    private static int resetPlayer(CommandSourceStack source, ServerPlayer target) {
        usageStore.reset(target.getUUID());
        usageStore.save();
        source.sendSuccess(() -> Component.literal("Đã reset số lần dùng Master Ball của " + target.getScoreboardName()), true);
        return 1;
    }

    private static int setPlayer(CommandSourceStack source, ServerPlayer target, int value) {
        usageStore.set(target.getUUID(), value);
        usageStore.save();
        source.sendSuccess(() -> Component.literal("Đã set " + target.getScoreboardName() + " = " + value), true);
        return 1;
    }

    private static int reloadConfig(CommandSourceStack source) {
        config = Config.load(CONFIG_PATH);
        usageStore.load();
        source.sendSuccess(() -> Component.literal("Đã reload Master Ball Limit config + data."), true);
        return 1;
    }

    private static void sendPlayerMessage(ServerPlayer player, String message) {
        Component text = Component.literal(message);
        player.displayClientMessage(text, true);
        player.sendSystemMessage(text);
    }

    private static String applyPlaceholders(String raw, int used, int limit) {
        return raw
            .replace("{used}", Integer.toString(used))
            .replace("{limit}", Integer.toString(limit));
    }

    private static Method findCancelMethod() {
        try {
            Method method = Cancelable.class.getDeclaredMethod("cancel");
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Không tìm thấy method cancel() của Cobblemon Cancelable event", ex);
        }
    }

    private static void reflectCancel(Cancelable event) {
        try {
            CANCEL_METHOD.invoke(event);
        } catch (ReflectiveOperationException ex) {
            LOGGER.error("Không cancel được Cobblemon event bằng reflection", ex);
        }
    }
}
