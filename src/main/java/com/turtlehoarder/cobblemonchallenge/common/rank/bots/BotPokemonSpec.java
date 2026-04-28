package com.turtlehoarder.cobblemonchallenge.common.rank.bots;

import java.util.List;
import java.util.StringJoiner;

public class BotPokemonSpec {
    private String species;
    private int level = 50;
    private String ability;
    private String nature;
    private String item;
    private String role;
    private List<String> tags = List.of();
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
        joiner.add(clean(this.species));
        joiner.add("level=" + Math.max(1, this.level <= 0 ? fallbackLevel : this.level));
        addIfPresent(joiner, "ability", this.ability);
        addIfPresent(joiner, "nature", this.nature);
        addIfPresent(joiner, "held_item", this.item);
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
