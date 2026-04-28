package com.turtlehoarder.cobblemonchallenge.common.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeam;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamSelectionContext;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamSelectionResult;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamService;
import com.turtlehoarder.cobblemonchallenge.common.rank.bots.BotTeamValidationReport;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class BotTeamReloadCommand {
    private BotTeamReloadCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)CommandManager.literal((String)"rankbot")
            .requires(source -> source.hasPermissionLevel(2)))
            .then(((LiteralArgumentBuilder)CommandManager.literal((String)"team"))
                .then(CommandManager.literal((String)"reload").executes(c -> BotTeamReloadCommand.reload((ServerCommandSource)c.getSource())))
                .then(CommandManager.literal((String)"validate").executes(c -> BotTeamReloadCommand.validate((ServerCommandSource)c.getSource())))
                .then(CommandManager.literal((String)"list").then(CommandManager.argument((String)"rank", (ArgumentType)StringArgumentType.word()).executes(c -> BotTeamReloadCommand.list((ServerCommandSource)c.getSource(), StringArgumentType.getString((CommandContext)c, (String)"rank")))))
                .then(CommandManager.literal((String)"info").then(CommandManager.argument((String)"teamId", (ArgumentType)StringArgumentType.word()).executes(c -> BotTeamReloadCommand.info((ServerCommandSource)c.getSource(), StringArgumentType.getString((CommandContext)c, (String)"teamId")))))
                .then(CommandManager.literal((String)"picktest").then(CommandManager.argument((String)"rank", (ArgumentType)StringArgumentType.word()).then(CommandManager.argument((String)"format", (ArgumentType)StringArgumentType.word()).then(CommandManager.argument((String)"difficultyMode", (ArgumentType)StringArgumentType.word()).executes(c -> BotTeamReloadCommand.pickTest((ServerCommandSource)c.getSource(), StringArgumentType.getString((CommandContext)c, (String)"rank"), StringArgumentType.getString((CommandContext)c, (String)"format"), StringArgumentType.getString((CommandContext)c, (String)"difficultyMode")))))))));
    }

    private static int reload(ServerCommandSource source) {
        BotTeamValidationReport report = BotTeamService.INSTANCE.reload();
        source.sendFeedback(() -> Text.literal((String)("Rank bot teams reloaded: " + report.getValidCount() + " valid, " + report.getInvalidCount() + " invalid.")).formatted(Formatting.GREEN), true);
        return 1;
    }

    private static int validate(ServerCommandSource source) {
        BotTeamValidationReport report = BotTeamService.INSTANCE.reload();
        source.sendFeedback(() -> Text.literal((String)("Rank bot team validation: " + report.getValidCount() + " valid, " + report.getInvalidCount() + " invalid.")).formatted(Formatting.GOLD), false);
        for (CombatRank rank : CombatRank.values()) {
            int valid = report.getValidCount(rank);
            int invalid = report.getInvalidCount(rank);
            source.sendFeedback(() -> Text.literal((String)(rank.name() + ": " + valid + " valid, " + invalid + " invalid")).formatted(valid > 0 ? Formatting.GREEN : Formatting.GRAY), false);
        }
        List<BotTeamValidationReport.Entry> invalidEntries = report.getInvalidEntries();
        for (int index = 0; index < Math.min(5, invalidEntries.size()); ++index) {
            BotTeamValidationReport.Entry entry = invalidEntries.get(index);
            source.sendFeedback(() -> Text.literal((String)("Invalid: " + entry.path().getFileName() + " - " + String.join("; ", entry.messages()))).formatted(Formatting.RED), false);
        }
        return report.getInvalidCount() == 0 ? 1 : 0;
    }

    private static int list(ServerCommandSource source, String rankValue) {
        CombatRank rank = parseRank(source, rankValue);
        if (rank == null) {
            return 0;
        }
        List<BotTeam> teams = BotTeamService.INSTANCE.getTeams(rank);
        if (teams.isEmpty()) {
            source.sendError((Text)Text.literal((String)("No valid rank bot teams loaded for " + rank.name() + ".")));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Rank bot teams for " + rank.name() + ":")).formatted(Formatting.GOLD), false);
        for (BotTeam team : teams) {
            source.sendFeedback(() -> Text.literal((String)("- " + team.getId() + " | " + team.getFormat() + " | strength " + team.getEstimatedStrength() + " | weight " + team.getDifficultyWeight())).formatted(Formatting.WHITE), false);
        }
        return 1;
    }

    private static int info(ServerCommandSource source, String teamId) {
        BotTeam team = BotTeamService.INSTANCE.getTeam(teamId);
        if (team == null) {
            source.sendError((Text)Text.literal((String)("No loaded valid rank bot team found for id " + teamId + ".")));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Team " + team.getId())).formatted(Formatting.GOLD), false);
        source.sendFeedback(() -> Text.literal((String)("Rank " + team.getRank() + " | Format " + team.getFormat() + " | Competitive " + team.isCompetitive())).formatted(Formatting.WHITE), false);
        source.sendFeedback(() -> Text.literal((String)("Strength " + team.getEstimatedStrength() + " | Weight " + team.getDifficultyWeight() + " | Min difficulty " + team.getMinDifficultyMode())).formatted(Formatting.WHITE), false);
        source.sendFeedback(() -> Text.literal((String)("Pokemon: " + team.getPokemon().size() + " | Tags: " + String.join(", ", team.getStrategyTags()))).formatted(Formatting.GRAY), false);
        if (team.getWinPlan() != null && team.getWinPlan().getPrimary() != null) {
            source.sendFeedback(() -> Text.literal((String)("Plan: " + team.getWinPlan().getPrimary())).formatted(Formatting.GRAY), false);
        }
        return 1;
    }

    private static int pickTest(ServerCommandSource source, String rankValue, String format, String difficultyMode) {
        CombatRank rank = parseRank(source, rankValue);
        if (rank == null) {
            return 0;
        }
        BotTeamService.TeamPoolConfig config = BotTeamService.INSTANCE.getConfig();
        BotTeamSelectionContext context = new BotTeamSelectionContext(rank, format, difficultyMode, config.competitiveOnlyByDefault(), config.minStrength(rank), List.of());
        BotTeamSelectionResult result = BotTeamService.INSTANCE.selectTeam(context);
        if (!result.success()) {
            source.sendError((Text)Text.literal((String)("Pick test failed: " + result.reason())));
            return 0;
        }
        source.sendFeedback(() -> Text.literal((String)("Pick test selected " + result.team().getId() + " (" + result.reason() + ", candidates " + result.candidateCount() + ")")).formatted(Formatting.GREEN), false);
        return 1;
    }

    private static CombatRank parseRank(ServerCommandSource source, String rankValue) {
        try {
            return CombatRank.valueOf(rankValue.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException exception) {
            source.sendError((Text)Text.literal((String)"Invalid rank. Use: BRONZE, SILVER, GOLD, PLATINUM, DIAMOND, MASTER, LEGEND"));
            return null;
        }
    }
}
