package com.yourname.cobbleshopplus.validation;

import com.yourname.cobbleshopplus.config.ConfigManager;
import com.yourname.cobbleshopplus.config.LoadReport;
import com.yourname.cobbleshopplus.core.ItemIdUtil;
import com.yourname.cobbleshopplus.crates.CrateConfig;
import com.yourname.cobbleshopplus.crates.CrateReward;
import com.yourname.cobbleshopplus.crates.RewardType;

public class CrateConfigValidator implements ConfigValidator {
    @Override
    public void validate(LoadReport report) {
        for (CrateConfig crate : ConfigManager.crates().values()) {
            if (!ConfigManager.keys().keys.containsKey(crate.requiredKey)) {
                report.warnings.add("Crate " + crate.id + " references unknown key " + crate.requiredKey + ".");
            }
            for (CrateReward reward : crate.rewards) {
                if (reward.rewardType() == RewardType.ITEM && !ItemIdUtil.exists(reward.item)) {
                    report.warnings.add("Crate " + crate.id + " has unknown item reward " + reward.item + ".");
                }
                if (reward.rewardType() == RewardType.POKEMON && reward.pool != null && !reward.pool.isBlank() && !ConfigManager.pokemonPools().pools.containsKey(reward.pool)) {
                    report.warnings.add("Crate " + crate.id + " references unknown Pokemon pool " + reward.pool + ".");
                }
            }
        }
    }
}
