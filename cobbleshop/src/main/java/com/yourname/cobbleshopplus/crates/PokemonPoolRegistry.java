package com.yourname.cobbleshopplus.crates;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class PokemonPoolRegistry {
    public Map<String, PokemonPool> pools = new LinkedHashMap<>();

    public String randomSpecies(String poolId, Random random) {
        PokemonPool pool = pools.get(poolId);
        if (pool == null || pool.species.isEmpty()) {
            return "";
        }
        return pool.species.get(random.nextInt(pool.species.size()));
    }

    public int countSpecies() {
        int count = 0;
        for (PokemonPool pool : pools.values()) {
            count += pool.species.size();
        }
        return count;
    }

    public static class PokemonPool {
        public String id = "";
        public List<String> species = new ArrayList<>();
    }
}
