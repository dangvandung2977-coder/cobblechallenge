package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.turtlehoarder.cobblemonchallenge.common.CobblemonChallenge;
import com.turtlehoarder.cobblemonchallenge.common.rank.CombatRank;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BotTeamExampleGenerator {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public void generate(Path teamsRoot, BotTeamService.TeamPoolConfig config) {
        if (teamsRoot == null || config == null || !config.generateExampleTeams()) {
            return;
        }
        for (ExampleTeam example : this.examples()) {
            Path target = teamsRoot.resolve(example.group().name().toLowerCase()).resolve(example.rank().name().toLowerCase()).resolve(example.id() + ".json");
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS) && !config.overwriteExampleTeams()) {
                continue;
            }
            try {
                Files.createDirectories(target.getParent());
                Files.writeString(target, GSON.toJson(example.toJson()));
            }
            catch (IOException exception) {
                CobblemonChallenge.LOGGER.warn("Failed to write rank bot example team {}", target, exception);
            }
        }
    }

    private List<ExampleTeam> examples() {
        return List.of(
            new ExampleTeam("bronze-balanced-001", CombatRank.BRONZE, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "balance", 42, 45, List.of("lead", "pivot", "setup", "priority")),
            new ExampleTeam("bronze-offense-001", CombatRank.BRONZE, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "offense", 44, 55, List.of("lead", "wall_break", "setup", "speed")),
            new ExampleTeam("silver-balanced-001", CombatRank.SILVER, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "balance", 54, 55, List.of("lead", "pivot", "setup", "priority")),
            new ExampleTeam("silver-offense-001", CombatRank.SILVER, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "offense", 56, 65, List.of("lead", "wall_break", "setup", "speed")),
            new ExampleTeam("gold-balanced-001", CombatRank.GOLD, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "balance", 68, 60, List.of("lead", "pivot", "setup", "priority")),
            new ExampleTeam("gold-offense-001", CombatRank.GOLD, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "offense", 70, 80, List.of("lead", "wall_break", "setup", "speed")),
            new ExampleTeam("platinum-balanced-001", CombatRank.PLATINUM, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "balance", 74, 65, List.of("pivot", "hazards", "setup", "priority")),
            new ExampleTeam("platinum-bulky-001", CombatRank.PLATINUM, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "bulky", 76, 70, List.of("bulk", "pivot", "status", "cleanup")),
            new ExampleTeam("diamond-bulky-offense-001", CombatRank.DIAMOND, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "bulky_offense", 83, 90, List.of("pivot", "wall_break", "setup", "priority")),
            new ExampleTeam("diamond-hyper-offense-001", CombatRank.DIAMOND, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "hyper_offense", 85, 100, List.of("lead", "setup", "speed", "priority")),
            new ExampleTeam("master-balance-001", CombatRank.MASTER, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "balance", 89, 90, List.of("pivot", "hazards", "wall_break", "cleanup")),
            new ExampleTeam("master-pressure-001", CombatRank.MASTER, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "pressure", 91, 105, List.of("pressure", "pivot", "setup", "priority")),
            new ExampleTeam("legend-brutal-001", CombatRank.LEGEND, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "brutal_balance", 95, 120, List.of("balance", "pivot", "setup", "priority")),
            new ExampleTeam("legend-brutal-002", CombatRank.LEGEND, BotTeam.BattleGroup.SINGLES, "STANDARD_6V6", "brutal_offense", 97, 130, List.of("lead", "wall_break", "setup", "priority")),
            new ExampleTeam("bronze-tailwind-001", CombatRank.BRONZE, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_6V6", "tailwind", 42, 45, List.of("doubles", "tailwind", "spread", "protect")),
            new ExampleTeam("bronze-tailwind-4v4-001", CombatRank.BRONZE, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_4v4", "tailwind", 42, 45, List.of("doubles", "tailwind", "spread", "protect")),
            new ExampleTeam("bronze-trickroom-001", CombatRank.BRONZE, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_6V6", "trickroom", 43, 50, List.of("doubles", "trick_room", "bulk", "protect")),
            new ExampleTeam("silver-tailwind-001", CombatRank.SILVER, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_6V6", "tailwind", 54, 60, List.of("doubles", "tailwind", "spread", "protect")),
            new ExampleTeam("silver-tailwind-4v4-001", CombatRank.SILVER, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_4v4", "tailwind", 54, 60, List.of("doubles", "tailwind", "spread", "protect")),
            new ExampleTeam("silver-trickroom-001", CombatRank.SILVER, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_6V6", "trickroom", 55, 65, List.of("doubles", "trick_room", "bulk", "protect")),
            new ExampleTeam("gold-tailwind-001", CombatRank.GOLD, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_6V6", "tailwind", 68, 70, List.of("doubles", "tailwind", "spread", "protect")),
            new ExampleTeam("gold-tailwind-4v4-001", CombatRank.GOLD, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_4v4", "tailwind", 68, 70, List.of("doubles", "tailwind", "spread", "protect")),
            new ExampleTeam("gold-trickroom-002", CombatRank.GOLD, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_6V6", "trickroom", 69, 75, List.of("doubles", "trick_room", "bulk", "protect")),
            new ExampleTeam("platinum-tailwind-4v4-001", CombatRank.PLATINUM, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_4v4", "tailwind", 74, 80, List.of("doubles", "tailwind", "spread", "protect")),
            new ExampleTeam("diamond-tailwind-001", CombatRank.DIAMOND, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_6V6", "tailwind_pressure", 84, 95, List.of("doubles", "tailwind", "spread", "priority")),
            new ExampleTeam("diamond-tailwind-4v4-001", CombatRank.DIAMOND, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_4v4", "tailwind_pressure", 84, 95, List.of("doubles", "tailwind", "spread", "priority")),
            new ExampleTeam("master-tailwind-4v4-001", CombatRank.MASTER, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_4v4", "tailwind_pressure", 90, 110, List.of("doubles", "tailwind", "spread", "priority")),
            new ExampleTeam("legend-brutal-doubles-001", CombatRank.LEGEND, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_6V6", "brutal_doubles", 96, 125, List.of("doubles", "speed_control", "spread", "protect")),
            new ExampleTeam("legend-brutal-doubles-4v4-001", CombatRank.LEGEND, BotTeam.BattleGroup.DOUBLES, "STANDARD_DOUBLES_4v4", "brutal_doubles", 96, 125, List.of("doubles", "speed_control", "spread", "protect"))
        );
    }

    private record ExampleTeam(String id, CombatRank rank, BotTeam.BattleGroup group, String format, String style, int strength, int weight, List<String> tags) {
        private Map<String, Object> toJson() {
            LinkedHashMap<String, Object> root = new LinkedHashMap<>();
            root.put("id", this.id);
            root.put("rank", this.rank.name());
            root.put("format", this.format);
            root.put("competitive", true);
            root.put("estimatedStrength", this.strength);
            root.put("difficultyWeight", this.weight);
            root.put("minDifficultyMode", this.rank.ordinal() >= CombatRank.DIAMOND.ordinal() ? "ALWAYS_HARD" : "NORMAL");
            root.put("strategyTags", this.tags);
            root.put("preferredLeadTags", List.of("pivot", "lead"));
            root.put("winPlan", this.winPlan());
            root.put("aiPlan", this.aiPlan());
            root.put("pokemon", this.pokemon());
            return root;
        }

        private Map<String, Object> winPlan() {
            LinkedHashMap<String, Object> plan = new LinkedHashMap<>();
            plan.put("primary", "Use " + this.style + " pressure to create a late-game cleanup.");
            plan.put("earlyGame", List.of("lead_pressure", "scout"));
            plan.put("midGame", List.of("pivot", "wall_break"));
            plan.put("lateGame", List.of("setup_sweeper", "priority_cleanup"));
            return plan;
        }

        private Map<String, Object> aiPlan() {
            LinkedHashMap<String, Object> plan = new LinkedHashMap<>();
            boolean doubles = this.group == BotTeam.BattleGroup.DOUBLES;
            boolean trickRoom = this.style.contains("trickroom");
            boolean offense = this.style.contains("offense") || this.style.contains("pressure") || this.style.contains("brutal");
            plan.put("archetype", doubles ? (trickRoom ? "TRICK_ROOM" : "TAILWIND_BALANCE") : (offense ? "SINGLES_BULKY_OFFENSE" : "SINGLES_BALANCE"));
            plan.put("battleStyle", offense ? "AGGRESSIVE" : "TEMPO");
            plan.put("openerTags", doubles ? (trickRoom ? List.of("trick_room_setter", "fake_out", "redirection", "bulky") : List.of("tailwind", "fake_out", "pivot", "spread")) : List.of("lead", "pivot", "hazards", "speed"));
            plan.put("earlyTurnPriorities", doubles ? (trickRoom ? List.of("enable_trick_room", "protect_setter", "position_sweeper") : List.of("set_tailwind", "gain_position", "avoid_double_target")) : List.of("scout", "gain_position", "setup_safe"));
            plan.put("midGamePriorities", doubles ? List.of("speed_control", "focus_fire", "spread_pressure") : List.of("pivot", "wall_break", "force_switch"));
            plan.put("lateGamePriorities", List.of("preserve_win_condition", "priority_cleanup", "secure_ko"));
            plan.put("preserveRoles", List.of("win_condition", "speed_control", "priority_cleanup"));
            plan.put("moveRules", this.moveRules(doubles));
            plan.put("targetRules", this.targetRules(doubles));
            plan.put("switchRules", this.switchRules());
            plan.put("protectRules", this.protectRules(doubles));
            return plan;
        }

        private Map<String, Object> moveRules(boolean doubles) {
            LinkedHashMap<String, Object> rules = new LinkedHashMap<>();
            LinkedHashMap<String, Integer> weights = new LinkedHashMap<>();
            weights.put("protect", doubles ? 70 : 5);
            weights.put("swordsdance", 45);
            weights.put("voltswitch", 50);
            weights.put("earthquake", doubles ? 45 : 65);
            rules.put("moveWeights", weights);
            rules.put("earlySetupMoves", List.of("swordsdance", "nastyplot"));
            rules.put("spreadMoves", doubles ? List.of("earthquake", "rockslide", "heatwave") : List.of());
            rules.put("priorityMoves", List.of("extremespeed", "iceshard"));
            return rules;
        }

        private Map<String, Object> targetRules(boolean doubles) {
            LinkedHashMap<String, Object> rules = new LinkedHashMap<>();
            rules.put("preferKoTarget", true);
            rules.put("preferLowHpTarget", true);
            rules.put("focusFireInDoubles", doubles);
            rules.put("avoidImmuneTargets", true);
            return rules;
        }

        private Map<String, Object> switchRules() {
            LinkedHashMap<String, Object> rules = new LinkedHashMap<>();
            rules.put("allowStrategicSwitching", true);
            rules.put("switchOutBelowHpPercent", 25);
            rules.put("preserveBelowHpPercent", 35);
            rules.put("switchOutTags", List.of("bad_matchup", "threatened"));
            return rules;
        }

        private Map<String, Object> protectRules(boolean doubles) {
            LinkedHashMap<String, Object> rules = new LinkedHashMap<>();
            rules.put("useProtectInDoubles", doubles);
            rules.put("protectBelowHpPercent", doubles ? 45 : 10);
            rules.put("protectKeySetupPartner", doubles);
            rules.put("punishExpectedDoubleTarget", doubles);
            return rules;
        }

        private List<Map<String, Object>> pokemon() {
            List<Map<String, Object>> pokemon;
            if (this.style.contains("hyper") || this.style.contains("offense")) {
                pokemon = List.of(
                    mon("garchomp", "roughskin", "jolly", "rockyhelmet", "physical_sweeper", List.of("earthquake", "dragonclaw", "swordsdance", "stoneedge"), ev(0, 252, 0, 0, 4, 252)),
                    mon("lucario", "innerfocus", "jolly", "lifeorb", "setup_sweeper", List.of("closecombat", "meteormash", "swordsdance", "extremespeed"), ev(0, 252, 0, 0, 4, 252)),
                    mon("togekiss", "serenegrace", "timid", "leftovers", "special_attacker", List.of("airslash", "aurasphere", "nastyplot", "roost"), ev(0, 0, 4, 252, 0, 252)),
                    mon("rotom", "wash", "levitate", "bold", "sitrusberry", "pivot", List.of("hydropump", "voltswitch", "willowisp", "painsplit"), ev(252, 0, 196, 0, 60, 0), List.of("wash-appliance")),
                    mon("weavile", "pressure", "jolly", "focussash", "revenge_killer", List.of("iciclecrash", "nightslash", "iceshard", "swordsdance"), ev(0, 252, 0, 0, 4, 252)),
                    mon("milotic", "marvelscale", "calm", "leftovers", "bulky_water", List.of("scald", "recover", "icebeam", "haze"), ev(252, 0, 80, 0, 176, 0))
                );
            } else {
                pokemon = List.of(
                    mon("garchomp", "roughskin", "jolly", "rockyhelmet", "physical_sweeper", List.of("earthquake", "dragonclaw", "swordsdance", "stealthrock"), ev(0, 252, 0, 0, 4, 252)),
                    mon("milotic", "marvelscale", "calm", "leftovers", "bulky_water", List.of("scald", "recover", "icebeam", "haze"), ev(252, 0, 80, 0, 176, 0)),
                    mon("togekiss", "serenegrace", "timid", "leftovers", "special_attacker", List.of("airslash", "aurasphere", "nastyplot", "roost"), ev(0, 0, 4, 252, 0, 252)),
                    mon("lucario", "innerfocus", "jolly", "lifeorb", "priority_cleanup", List.of("closecombat", "meteormash", "swordsdance", "extremespeed"), ev(0, 252, 0, 0, 4, 252)),
                    mon("spiritomb", "pressure", "careful", "sitrusberry", "utility", List.of("shadowball", "darkpulse", "willowisp", "suckerpunch"), ev(252, 0, 80, 0, 176, 0)),
                    mon("rotom", "wash", "levitate", "bold", "sitrusberry", "pivot", List.of("hydropump", "voltswitch", "willowisp", "painsplit"), ev(252, 0, 196, 0, 60, 0), List.of("wash-appliance"))
                );
            }
            return this.format.contains("_4v4") ? pokemon.subList(0, 4) : pokemon;
        }

        private static Map<String, Object> mon(String species, String ability, String nature, String item, String role, List<String> moves, Map<String, Integer> evs) {
            return mon(species, null, ability, nature, item, role, moves, evs, List.of());
        }

        private static Map<String, Object> mon(String species, String form, String ability, String nature, String item, String role, List<String> moves, Map<String, Integer> evs, List<String> aspects) {
            LinkedHashMap<String, Object> mon = new LinkedHashMap<>();
            mon.put("species", species);
            if (form != null && !form.isBlank()) {
                mon.put("form", form);
            }
            if (aspects != null && !aspects.isEmpty()) {
                mon.put("aspects", aspects);
            }
            mon.put("level", 50);
            mon.put("ability", ability);
            mon.put("nature", nature);
            mon.put("item", item);
            mon.put("role", role);
            mon.put("tags", List.of(role, "example"));
            mon.put("moves", moves);
            mon.put("evs", evs);
            mon.put("ivs", iv(31, 31, 31, 31, 31, 31));
            if (role.contains("sweeper") || role.contains("win_condition")) {
                mon.put("canTerastallize", true);
                mon.put("teraType", species.equals("garchomp") ? "ground" : "steel");
                mon.put("gimmickPriority", 80);
            }
            if (species.equals("lucario")) {
                mon.put("canMegaEvolve", true);
                mon.put("megaStone", "lucarionite");
                mon.put("gimmickPriority", 90);
            }
            if (species.equals("togekiss")) {
                mon.put("canUseZMove", true);
                mon.put("zCrystal", "flyiniumz");
                mon.put("zMove", "supersonicskystrike");
                mon.put("gimmickPriority", 55);
            }
            return mon;
        }

        private static Map<String, Integer> ev(int hp, int atk, int def, int spa, int spd, int spe) {
            return statMap(hp, atk, def, spa, spd, spe);
        }

        private static Map<String, Integer> iv(int hp, int atk, int def, int spa, int spd, int spe) {
            return statMap(hp, atk, def, spa, spd, spe);
        }

        private static Map<String, Integer> statMap(int hp, int atk, int def, int spa, int spd, int spe) {
            LinkedHashMap<String, Integer> stats = new LinkedHashMap<>();
            stats.put("hp", hp);
            stats.put("atk", atk);
            stats.put("def", def);
            stats.put("spa", spa);
            stats.put("spd", spd);
            stats.put("spe", spe);
            return stats;
        }
    }
}
