package com.example.cobblealerts.notify;

import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.entity.SpawnEvent;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.example.cobblealerts.config.ConfigManager;
import com.example.cobblealerts.config.MessageConfig;
import com.example.cobblealerts.config.ModConfig;
import com.example.cobblealerts.spawn.SpawnFilterService;
import com.example.cobblealerts.spawn.SpawnTrackingService;
import com.example.cobblealerts.spawn.TrackedSpawn;
import com.example.cobblealerts.util.PokemonCategoryUtil;
import com.example.cobblealerts.util.RarePokemonCategory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.class_1297;
import net.minecraft.class_1937;
import net.minecraft.class_1959;
import net.minecraft.class_2338;
import net.minecraft.class_243;
import net.minecraft.class_2561;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.class_3417;
import net.minecraft.class_5250;
import net.minecraft.class_5321;
import net.minecraft.class_6880;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;

public final class NearbySpawnNotificationService {
    private final ConfigManager configManager;
    private final SpawnTrackingService spawnTrackingService;
    private final SpawnFilterService spawnFilterService;
    private final MessageFormatter formatter;
    private final AnnouncementDispatcher dispatcher;
    private final Logger logger;

    public NearbySpawnNotificationService(
            ConfigManager configManager,
            SpawnTrackingService spawnTrackingService,
            SpawnFilterService spawnFilterService,
            MessageFormatter formatter,
            AnnouncementDispatcher dispatcher,
            Logger logger
    ) {
        this.configManager = configManager;
        this.spawnTrackingService = spawnTrackingService;
        this.spawnFilterService = spawnFilterService;
        this.formatter = formatter;
        this.dispatcher = dispatcher;
        this.logger = logger;
    }

    public void register() {
        CobblemonEvents.POKEMON_ENTITY_SPAWN.subscribe((SpawnEvent<PokemonEntity> event) -> onPokemonSpawned(event));
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof PokemonEntity pokemonEntity) {
                observePokemonEntity(pokemonEntity, "entity_load");
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(this::onEndServerTick);
    }

    private void onPokemonSpawned(SpawnEvent<PokemonEntity> event) {
        observePokemonEntity(event.getEntity(), "cobblemon_spawn_event");
    }

    private void observePokemonEntity(PokemonEntity entity, String source) {
        if (!entity.getPokemon().isWild()) {
            logger.debug(
                    "Ignored non-wild spawn candidate via {}: pokemon={}",
                    source,
                    entity.getPokemon().getDisplayName(false).getString()
            );
            return;
        }

        ModConfig.NearbySpawnAnnouncements config = configManager.get().getAnnouncements().getNearbySpawn();
        class_1937 world = entity.method_37908();
        if (!spawnTrackingService.isDimensionAllowed(config, world)) {
            return;
        }

        String ignoredReason = spawnFilterService.ignoreReason(config, entity);
        if (ignoredReason != null) {
            logger.info(
                    "Ignored spawn candidate via {}: pokemon={} reason={}",
                    source,
                    entity.getPokemon().getDisplayName(false).getString(),
                    ignoredReason
            );
            return;
        }

        SpawnAlertDescriptor descriptor = resolveSpawnAlert(entity, config);
        if (descriptor == null) {
            return;
        }

        UUID entityUuid = entity.method_5667();
        if (spawnTrackingService.get(entityUuid) != null) {
            return;
        }

        String dimensionId = entity.method_37908().method_27983().method_29177().toString();
        class_2338 position = entity.method_24515();
        @SuppressWarnings("unchecked")
        class_6880<class_1959> biome = (class_6880<class_1959>) entity.method_37908().method_23753(entity.method_24515());
        TrackedSpawn tracked = spawnTrackingService.register(
                entityUuid,
                descriptor.key(),
                descriptor.displayName(),
                dimensionId,
                position,
                formatter.humanizeBiome(biome)
        );

        logger.info(
                "Observed rare spawn candidate via {}: pokemon={} category={} pos={} {} {}",
                source,
                entity.getPokemon().getDisplayName(false).getString(),
                tracked.getCategoryKey(),
                tracked.getPosition().method_10263(),
                tracked.getPosition().method_10264(),
                tracked.getPosition().method_10260()
        );
        notifyPlayersForSpawn(entity, tracked, false);
    }

    private void notifyPlayersForSpawn(PokemonEntity entity, TrackedSpawn tracked, boolean lateEntry) {
        class_1937 rawWorld = entity.method_37908();
        if (!(rawWorld instanceof class_3218 world)) {
            return;
        }

        ModConfig.NearbySpawnAnnouncements config = configManager.get().getAnnouncements().getNearbySpawn();
        List<class_3222> onlinePlayers = eligiblePlayers(world, tracked, false);
        List<class_3222> recipients = new ArrayList<>();
        for (class_3222 player : onlinePlayers) {
            if (!spawnTrackingService.hasNotified(tracked.getEntityUuid(), player)) {
                recipients.add(player);
            }
        }

        if (recipients.isEmpty()) {
            return;
        }

        NearbyPlayer nearbyPlayer = nearestPlayer(world, tracked, onlinePlayers);
        MessageConfig.MessageBundle bundle = bundleFor(tracked.getCategoryKey(), configManager.getMessages().getNearbySpawn());

        for (class_3222 player : recipients) {
            Map<String, String> placeholders = new HashMap<>(formatter.formatPosition(tracked.getPosition()));
            placeholders.put("pokemon", entity.getPokemon().getDisplayName(false).getString());
            placeholders.put("category", tracked.getCategoryDisplayName());
            placeholders.put("scale", String.format(Locale.ROOT, "%.2f", entity.getPokemon().getScaleModifier()));
            placeholders.put("distance", nearbyPlayer.distanceText());
            placeholders.put("near_distance", nearbyPlayer.distanceText());
            placeholders.put("player", nearbyPlayer.name());
            placeholders.put("near_player", nearbyPlayer.name());
            placeholders.put("nearest_player", nearbyPlayer.name());
            placeholders.put("biome", tracked.getBiomeName());
            placeholders.put("dimension", formatter.humanizeDimension((class_5321<class_1937>) world.method_27983()));

            String chatTemplate = appendNearbyPlayerIfMissing(
                    formatter.pickTemplate(bundle.getChat(), "&6{pokemon} &7spawned near &e{near_player}&7.")
            );
            if (chatTemplate == null) {
                continue;
            }

            class_5250 chatText = formatter.format(chatTemplate, placeholders);
            String actionbarTemplate = appendNearbyPlayerIfMissing(formatter.pickTemplate(bundle.getActionbar(), chatText.getString()));
            if (actionbarTemplate == null) {
                actionbarTemplate = chatText.getString();
            }
            class_5250 actionbarText = formatter.format(actionbarTemplate, placeholders);

            String titleTemplate = formatter.pickTemplate(bundle.getTitle(), "Rare Spawn Nearby");
            if (titleTemplate == null) {
                titleTemplate = "Rare Spawn Nearby";
            }
            class_5250 titleText = formatter.format(titleTemplate, placeholders);

            String subtitleTemplate = formatter.pickTemplate(bundle.getSubtitle(), "{pokemon} near {near_player}");
            if (subtitleTemplate == null) {
                subtitleTemplate = "{pokemon} near {near_player}";
            }
            class_5250 subtitleText = formatter.format(appendNearbyPlayerIfMissing(subtitleTemplate), placeholders);

            dispatcher.dispatch(
                    List.of(player),
                    new DispatchChannels(config.getChat(), config.getTitle(), config.getActionbar(), config.getSound().getEnabled()),
                    (class_2561) chatText,
                    (class_2561) actionbarText,
                    (class_2561) titleText,
                    (class_2561) subtitleText,
                    class_3417.field_14709
            );
            spawnTrackingService.markNotified(tracked.getEntityUuid(), player);
        }

        logger.info(
                "Dispatched {} nearby spawn alert for {} near {} to {} player(s){}",
                tracked.getCategoryKey(),
                entity.getPokemon().getDisplayName(false).getString(),
                nearbyPlayer.name(),
                recipients.size(),
                lateEntry ? " (late-entry)" : ""
        );
    }

    private SpawnAlertDescriptor resolveSpawnAlert(PokemonEntity entity, ModConfig.NearbySpawnAnnouncements config) {
        double scale = entity.getPokemon().getScaleModifier();
        ModConfig.SizeAlerts sizeAlerts = config.getSizeAlerts();
        if (sizeAlerts.getEnabled()) {
            if (sizeAlerts.getTinyEnabled() && scale < sizeAlerts.getTinyThreshold()) {
                return new SpawnAlertDescriptor("tiny", "Tiny");
            }
            if (sizeAlerts.getHugeEnabled() && scale > sizeAlerts.getHugeThreshold()) {
                return new SpawnAlertDescriptor("huge", "Huge");
            }
        }

        RarePokemonCategory category = PokemonCategoryUtil.INSTANCE.resolveSpawnCategory(entity.getPokemon());
        if (category == null || !PokemonCategoryUtil.INSTANCE.isNearbySpawnEnabled(config, category)) {
            return null;
        }

        return new SpawnAlertDescriptor(categoryKey(category), category.getDisplayName());
    }

    private String categoryKey(RarePokemonCategory category) {
        return switch (category) {
            case LEGENDARY -> "legendary";
            case MYTHICAL -> "mythical";
            case ULTRA_BEAST -> "ultra_beast";
            case PARADOX -> "paradox";
            case SHINY -> "shiny";
            case SHINY_LEGENDARY -> "shiny_legendary";
            case SHINY_MYTHICAL -> "shiny_mythical";
            case SHINY_ULTRA_BEAST -> "shiny_ultra_beast";
            case SHINY_PARADOX -> "shiny_paradox";
        };
    }

    private List<class_3222> eligiblePlayers(class_3218 world, TrackedSpawn tracked, boolean onlyNearbyPlayers) {
        List<class_3222> result = new ArrayList<>();
        double radius = configManager.get().getAnnouncements().getNearbySpawn().getRadius();

        for (class_3222 player : world.method_8503().method_3760().method_14571()) {
            boolean sameDimension = Objects.equals(player.method_51469().method_27983(), world.method_27983());
            if (onlyNearbyPlayers && (!sameDimension || tracked.distanceTo(player.method_19538()) > radius)) {
                continue;
            }
            result.add(player);
        }
        return result;
    }

    private NearbyPlayer nearestPlayer(class_3218 world, TrackedSpawn tracked, List<class_3222> players) {
        class_3222 nearest = null;
        double bestDistance = Double.MAX_VALUE;

        for (class_3222 player : players) {
            if (!Objects.equals(player.method_51469().method_27983(), world.method_27983())) {
                continue;
            }
            double distance = tracked.distanceTo(player.method_19538());
            if (distance < bestDistance) {
                nearest = player;
                bestDistance = distance;
            }
        }

        if (nearest == null) {
            for (class_3222 player : players) {
                double distance = tracked.distanceTo(player.method_19538());
                if (distance < bestDistance) {
                    nearest = player;
                    bestDistance = distance;
                }
            }
        }

        if (nearest == null) {
            return new NearbyPlayer("Unknown player", "unknown");
        }

        class_243 spawnCenter = tracked.getPosition().method_46558();
        return new NearbyPlayer(nearest.method_5477().getString(), formatter.formatDistance(nearest.method_19538(), spawnCenter));
    }

    private String appendNearbyPlayerIfMissing(String template) {
        if (template == null) {
            return null;
        }

        String normalized = template.toLowerCase(Locale.ROOT);
        if (normalized.contains("{near_player}") || normalized.contains("{nearest_player}") || normalized.contains("{player}")) {
            return template;
        }
        return template + " &7Near &e{near_player}&7.";
    }

    private MessageConfig.MessageBundle bundleFor(String categoryKey, MessageConfig.SpawnMessages messages) {
        return switch (categoryKey) {
            case "legendary" -> messages.getLegendary();
            case "mythical" -> messages.getMythical();
            case "ultra_beast" -> messages.getUltraBeast();
            case "paradox" -> messages.getParadox() != null ? messages.getParadox() : messages.getShiny();
            case "shiny" -> messages.getShiny();
            case "shiny_legendary" -> messages.getShinyLegendary();
            case "shiny_mythical" -> messages.getShinyMythical();
            case "shiny_ultra_beast" -> messages.getShinyUltraBeast();
            case "shiny_paradox" -> messages.getShinyParadox() != null ? messages.getShinyParadox() : messages.getShiny();
            case "tiny" -> messages.getTiny();
            case "huge" -> messages.getHuge();
            default -> messages.getShiny();
        };
    }

    private void onEndServerTick(MinecraftServer server) {
        ModConfig.NearbySpawnAnnouncements config = configManager.get().getAnnouncements().getNearbySpawn();
        spawnTrackingService.cleanup(server);
        if (!config.getAllowLateEntryNotification()) {
            return;
        }

        for (TrackedSpawn tracked : spawnTrackingService.activeSpawns()) {
            class_3218 world = worldFor(server, tracked.getDimensionId());
            if (world == null) {
                continue;
            }

            class_1297 entity = world.method_14190(tracked.getEntityUuid());
            if (entity instanceof PokemonEntity pokemonEntity) {
                notifyPlayersForSpawn(pokemonEntity, tracked, true);
            }
        }
    }

    private class_3218 worldFor(MinecraftServer server, String dimensionId) {
        for (class_3218 world : server.method_3738()) {
            if (Objects.equals(world.method_27983().method_29177().toString(), dimensionId)) {
                return world;
            }
        }
        return null;
    }

    private record SpawnAlertDescriptor(String key, String displayName) {
    }

    private record NearbyPlayer(String name, String distanceText) {
    }
}
