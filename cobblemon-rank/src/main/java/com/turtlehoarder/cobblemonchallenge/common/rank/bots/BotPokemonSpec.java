package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import java.util.List;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class BotPokemonSpec {
    private String species;
    private String form;
    private int level = 50;
    private String ability;
    private String nature;
    private String item;
    private String role;
    private List<String> tags = List.of();
    private List<String> aspects = List.of();
    private List<String> moves = List.of();
    private EVs evs = new EVs();
    private IVs ivs = IVs.perfect();
    private String teraType;
    private boolean canTerastallize;
    private String zMove;
    private String zCrystal;
    private boolean canUseZMove;
    private String megaStone;
    private boolean canMegaEvolve;
    private int gimmickPriority;

    public String getSpecies() {
        return this.species;
    }

    public int getLevel() {
        return this.level <= 0 ? 50 : this.level;
    }

    public String getForm() {
        return this.form;
    }

    public String getAbility() {
        return this.ability;
    }

    public String getNature() {
        return this.nature;
    }

    public String getItem() {
        return this.item;
    }

    public String getRole() {
        return this.role;
    }

    public List<String> getTags() {
        return this.tags == null ? List.of() : this.tags;
    }

    public List<String> getAspects() {
        return this.aspects == null ? List.of() : this.aspects;
    }

    public List<String> getMoves() {
        return this.moves == null ? List.of() : this.moves;
    }

    public EVs getEvs() {
        return this.evs == null ? new EVs() : this.evs;
    }

    public IVs getIvs() {
        return this.ivs == null ? IVs.perfect() : this.ivs;
    }

    public String getTeraType() {
        return this.teraType;
    }

    public boolean canTerastallize() {
        return this.canTerastallize;
    }

    public String getZMove() {
        return this.zMove;
    }

    public String getZCrystal() {
        return this.zCrystal;
    }

    public boolean canUseZMove() {
        return this.canUseZMove;
    }

    public String getMegaStone() {
        return this.megaStone;
    }

    public boolean canMegaEvolve() {
        return this.canMegaEvolve;
    }

    public int getGimmickPriority() {
        return this.gimmickPriority;
    }

    public boolean hasTeraMetadata() {
        return this.canTerastallize || isPresent(this.teraType);
    }

    public boolean hasZMoveMetadata() {
        return this.canUseZMove || isPresent(this.zMove) || isPresent(this.zCrystal);
    }

    public boolean hasMegaMetadata() {
        return this.canMegaEvolve || isPresent(this.megaStone);
    }

    public String toPokemonPropertiesString(int fallbackLevel) {
        StringJoiner joiner = new StringJoiner(" ");
        SpeciesProperties speciesProperties = this.resolveSpeciesProperties();
        joiner.add(speciesProperties.species());
        addIfPresent(joiner, "form", speciesProperties.form());
        joiner.add("level=" + Math.max(1, this.level <= 0 ? fallbackLevel : this.level));
        addIfPresent(joiner, "ability", this.ability);
        addIfPresent(joiner, "nature", this.nature);
        addIfPresent(joiner, "held_item", this.resolveHeldItemId());
        if (!this.getMoves().isEmpty()) {
            joiner.add("moves=" + String.join(",", this.getMoves()));
        }
        EVs safeEvs = this.getEvs();
        joiner.add("hp_ev=" + safeEvs.hp);
        joiner.add("attack_ev=" + safeEvs.atk);
        joiner.add("defence_ev=" + safeEvs.def);
        joiner.add("special_attack_ev=" + safeEvs.spa);
        joiner.add("special_defence_ev=" + safeEvs.spd);
        joiner.add("speed_ev=" + safeEvs.spe);
        IVs safeIvs = this.getIvs();
        joiner.add("hp_iv=" + safeIvs.hp);
        joiner.add("attack_iv=" + safeIvs.atk);
        joiner.add("defence_iv=" + safeIvs.def);
        joiner.add("special_attack_iv=" + safeIvs.spa);
        joiner.add("special_defence_iv=" + safeIvs.spd);
        joiner.add("speed_iv=" + safeIvs.spe);
        return joiner.toString();
    }

    public String getResolvedSpecies() {
        return this.resolveSpeciesProperties().species();
    }

    public String getResolvedForm() {
        return this.resolveSpeciesProperties().form();
    }

    private SpeciesProperties resolveSpeciesProperties() {
        String speciesValue = clean(this.species);
        String formValue = normalizeFormId(clean(this.form));
        if (!formValue.isBlank()) {
            return new SpeciesProperties(speciesValue, formValue);
        }
        return switch (compactKey(speciesValue)) {
            case "rotomheat" -> new SpeciesProperties("rotom", "heat");
            case "rotomwash" -> new SpeciesProperties("rotom", "wash");
            case "rotomfrost" -> new SpeciesProperties("rotom", "frost");
            case "rotomfan" -> new SpeciesProperties("rotom", "fan");
            case "rotommow" -> new SpeciesProperties("rotom", "mow");
            default -> new SpeciesProperties(speciesValue, formValue);
        };
    }

    private String resolveHeldItemId() {
        if (this.item == null || this.item.isBlank()) {
            return null;
        }
        String value = clean(this.item);
        String normalized = value.toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        LinkedHashSet<String> candidates = new LinkedHashSet<>();
        addItemCandidates(candidates, normalized);
        String berryNormalized = normalizeBerryId(normalized);
        if (!berryNormalized.equals(normalized)) {
            addItemCandidates(candidates, berryNormalized);
        }
        String explicit = firstRegisteredItem(candidates);
        if (explicit != null) {
            return explicit;
        }
        String compact = compactKey(normalized);
        for (Identifier id : Registries.ITEM.getIds()) {
            if (compactKey(id.toString()).equals(compact) || compactKey(id.getPath()).equals(compact)) {
                return id.toString();
            }
        }
        return null;
    }

    private static void addItemCandidates(Set<String> candidates, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        candidates.add(value);
        int namespaceSeparator = value.indexOf(':');
        if (namespaceSeparator >= 0) {
            String namespace = value.substring(0, namespaceSeparator);
            String path = value.substring(namespaceSeparator + 1);
            candidates.add(namespace + ":" + path);
            return;
        }
        candidates.add("cobblemon:" + value);
        candidates.add("minecraft:" + value);
    }

    private static String normalizeBerryId(String value) {
        String compact = compactKey(value);
        if (compact.endsWith("berry") && !value.endsWith("_berry") && compact.length() > "berry".length()) {
            return compact.substring(0, compact.length() - "berry".length()) + "_berry";
        }
        return value;
    }

    private static String firstRegisteredItem(Set<String> candidates) {
        for (String candidate : candidates) {
            Identifier id = Identifier.tryParse(candidate);
            if (id != null && Registries.ITEM.containsId(id)) {
                return id.toString();
            }
        }
        return null;
    }

    private static void addIfPresent(StringJoiner joiner, String key, String value) {
        if (value != null && !value.isBlank()) {
            joiner.add(key + "=" + clean(value));
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }

    private static String compactKey(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace(":", "").replace("_", "").replace("-", "").replace(" ", "");
    }

    private static String normalizeFormId(String value) {
        return switch (compactKey(value)) {
            case "rotomheat" -> "heat";
            case "rotomwash" -> "wash";
            case "rotomfrost" -> "frost";
            case "rotomfan" -> "fan";
            case "rotommow" -> "mow";
            default -> value;
        };
    }

    private record SpeciesProperties(String species, String form) {
    }

    public static class EVs {
        private int hp;
        private int atk;
        private int def;
        private int spa;
        private int spd;
        private int spe;

        public int total() {
            return this.hp + this.atk + this.def + this.spa + this.spd + this.spe;
        }

        public int hp() {
            return this.hp;
        }

        public int atk() {
            return this.atk;
        }

        public int def() {
            return this.def;
        }

        public int spa() {
            return this.spa;
        }

        public int spd() {
            return this.spd;
        }

        public int spe() {
            return this.spe;
        }
    }

    public static class IVs {
        private int hp = 31;
        private int atk = 31;
        private int def = 31;
        private int spa = 31;
        private int spd = 31;
        private int spe = 31;

        public static IVs perfect() {
            return new IVs();
        }

        public int hp() {
            return this.hp;
        }

        public int atk() {
            return this.atk;
        }

        public int def() {
            return this.def;
        }

        public int spa() {
            return this.spa;
        }

        public int spd() {
            return this.spd;
        }

        public int spe() {
            return this.spe;
        }
    }
}
