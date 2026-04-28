package com.yourname.cobbleshopplus.config;

import com.yourname.cobbleshopplus.crates.PokemonPoolRegistry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DefaultPokemonPools {
    private DefaultPokemonPools() {
    }

    public static Map<String, PokemonPoolRegistry.PokemonPool> pools() {
        Map<String, PokemonPoolRegistry.PokemonPool> pools = new LinkedHashMap<>();
        pools.put("gen1.json", pool("gen1", List.of(
                "abra", "aerodactyl", "alakazam", "arbok", "arcanine", "articuno", "beedrill", "bellsprout", "blastoise", "bulbasaur", "butterfree", "caterpie",
                "chansey", "charizard", "charmander", "charmeleon", "clefable", "clefairy", "cloyster", "cubone", "dewgong", "diglett", "ditto", "dodrio",
                "doduo", "dragonair", "dragonite", "dratini", "drowzee", "dugtrio", "eevee", "ekans", "electabuzz", "electrode", "exeggcute", "exeggutor",
                "farfetchd", "fearow", "flareon", "gastly", "gengar", "geodude", "gloom", "golbat", "goldeen", "golduck", "golem", "graveler",
                "grimer", "growlithe", "gyarados", "haunter", "hitmonchan", "hitmonlee", "horsea", "hypno", "ivysaur", "jigglypuff", "jolteon", "jynx",
                "kabuto", "kabutops", "kadabra", "kakuna", "kangaskhan", "kingler", "koffing", "krabby", "lapras", "lickitung", "machamp", "machoke",
                "machop", "magikarp", "magmar", "magnemite", "magneton", "mankey", "marowak", "meowth", "metapod", "mew", "mewtwo", "moltres",
                "mrmime", "muk", "nidoking", "nidoqueen", "nidoranf", "nidoranm", "nidorina", "nidorino", "ninetales", "oddish", "omanyte", "omastar",
                "onix", "paras", "parasect", "persian", "pidgeot", "pidgeotto", "pidgey", "pikachu", "pinsir", "poliwag", "poliwhirl", "poliwrath",
                "ponyta", "porygon", "primeape", "psyduck", "raichu", "rapidash", "raticate", "rattata", "rhydon", "rhyhorn", "sandshrew", "sandslash",
                "scyther", "seadra", "seaking", "seel", "shellder", "slowbro", "slowpoke", "snorlax", "spearow", "squirtle", "starmie", "staryu",
                "tangela", "tauros", "tentacool", "tentacruel", "vaporeon", "venomoth", "venonat", "venusaur", "victreebel", "vileplume", "voltorb", "vulpix",
                "wartortle", "weedle", "weepinbell", "weezing", "wigglytuff", "zapdos", "zubat"
        )));
        pools.put("gen2.json", pool("gen2", List.of(
                "aipom", "ampharos", "ariados", "azumarill", "bayleef", "bellossom", "blissey", "celebi", "chikorita", "chinchou", "cleffa", "corsola",
                "crobat", "croconaw", "cyndaquil", "delibird", "donphan", "dunsparce", "elekid", "entei", "espeon", "feraligatr", "flaaffy", "forretress",
                "furret", "girafarig", "gligar", "granbull", "heracross", "hitmontop", "hooh", "hoothoot", "hoppip", "houndoom", "houndour", "igglybuff",
                "jumpluff", "kingdra", "lanturn", "larvitar", "ledian", "ledyba", "lugia", "magby", "magcargo", "mantine", "mareep", "marill",
                "meganium", "miltank", "misdreavus", "murkrow", "natu", "noctowl", "octillery", "phanpy", "pichu", "piloswine", "pineco", "politoed",
                "porygon2", "pupitar", "quagsire", "quilava", "qwilfish", "raikou", "remoraid", "scizor", "sentret", "shuckle", "skarmory", "skiploom",
                "slowking", "slugma", "smeargle", "smoochum", "sneasel", "snubbull", "spinarak", "stantler", "steelix", "sudowoodo", "suicune", "sunflora",
                "sunkern", "swinub", "teddiursa", "togepi", "togetic", "totodile", "typhlosion", "tyranitar", "tyrogue", "umbreon", "unown", "ursaring",
                "wobbuffet", "wooper", "xatu", "yanma"
        )));
        pools.put("gen3.json", pool("gen3", List.of(
                "absol", "aggron", "altaria", "anorith", "armaldo", "aron", "azurill", "bagon", "baltoy", "banette", "barboach", "beautifly",
                "beldum", "blaziken", "breloom", "cacnea", "cacturne", "camerupt", "carvanha", "cascoon", "castform", "chimecho", "clamperl", "claydol",
                "combusken", "corphish", "cradily", "crawdaunt", "delcatty", "deoxys", "dusclops", "duskull", "dustox", "electrike", "exploud", "feebas",
                "flygon", "gardevoir", "glalie", "gorebyss", "groudon", "grovyle", "grumpig", "gulpin", "hariyama", "huntail", "illumise", "jirachi",
                "kecleon", "kirlia", "kyogre", "lairon", "latias", "latios", "lileep", "linoone", "lombre", "lotad", "loudred", "ludicolo",
                "lunatone", "luvdisc", "makuhita", "manectric", "marshtomp", "masquerain", "mawile", "medicham", "meditite", "metagross", "metang", "mightyena",
                "milotic", "minun", "mudkip", "nincada", "ninjask", "nosepass", "numel", "nuzleaf", "pelipper", "plusle", "poochyena", "ralts",
                "rayquaza", "regice", "regirock", "registeel", "relicanth", "roselia", "sableye", "salamence", "sceptile", "sealeo", "seedot", "seviper",
                "sharpedo", "shedinja", "shelgon", "shiftry", "shroomish", "shuppet", "silcoon", "skitty", "slaking", "slakoth", "snorunt", "solrock",
                "spheal", "spinda", "spoink", "surskit", "swablu", "swalot", "swampert", "swellow", "taillow", "torchic", "torkoal", "trapinch",
                "treecko", "tropius", "vibrava", "vigoroth", "volbeat", "wailmer", "wailord", "walrein", "whiscash", "whismur", "wingull", "wurmple",
                "wynaut", "zangoose", "zigzagoon"
        )));
        pools.put("gen4.json", pool("gen4", List.of(
                "abomasnow", "ambipom", "arceus", "azelf", "bastiodon", "bibarel", "bidoof", "bonsly", "bronzong", "bronzor", "budew", "buizel",
                "buneary", "burmy", "carnivine", "chatot", "cherrim", "cherubi", "chimchar", "chingling", "combee", "cranidos", "cresselia", "croagunk",
                "darkrai", "dialga", "drapion", "drifblim", "drifloon", "dusknoir", "electivire", "empoleon", "finneon", "floatzel", "froslass", "gabite",
                "gallade", "garchomp", "gastrodon", "gible", "giratina", "glaceon", "glameow", "gliscor", "grotle", "happiny", "heatran", "hippopotas",
                "hippowdon", "honchkrow", "infernape", "kricketot", "kricketune", "leafeon", "lickilicky", "lopunny", "lucario", "lumineon", "luxio", "luxray",
                "magmortar", "magnezone", "mamoswine", "manaphy", "mantyke", "mesprit", "mimejr", "mismagius", "monferno", "mothim", "munchlax", "pachirisu",
                "palkia", "phione", "piplup", "porygonz", "prinplup", "probopass", "purugly", "rampardos", "regigigas", "rhyperior", "riolu", "roserade",
                "rotom", "shaymin", "shellos", "shieldon", "shinx", "skorupi", "skuntank", "snover", "spiritomb", "staraptor", "staravia", "starly",
                "stunky", "tangrowth", "togekiss", "torterra", "toxicroak", "turtwig", "uxie", "vespiquen", "weavile", "wormadam", "yanmega"
        )));
        pools.put("gen5.json", pool("gen5", List.of(
                "accelgor", "alomomola", "amoonguss", "archen", "archeops", "audino", "axew", "basculin", "beartic", "beheeyem", "bisharp", "blitzle",
                "boldore", "bouffalant", "braviary", "carracosta", "chandelure", "cinccino", "cobalion", "cofagrigus", "conkeldurr", "cottonee", "crustle", "cryogonal",
                "cubchoo", "darmanitan", "darumaka", "deerling", "deino", "dewott", "drilbur", "druddigon", "ducklett", "duosion", "durant", "dwebble",
                "eelektrik", "eelektross", "elgyem", "emboar", "emolga", "escavalier", "excadrill", "ferroseed", "ferrothorn", "foongus", "fraxure", "frillish",
                "galvantula", "garbodor", "genesect", "gigalith", "golett", "golurk", "gothita", "gothitelle", "gothorita", "gurdurr", "haxorus", "heatmor",
                "herdier", "hydreigon", "jellicent", "joltik", "karrablast", "keldeo", "klang", "klink", "klinklang", "krokorok", "krookodile", "kyurem",
                "lampent", "landorus", "larvesta", "leavanny", "liepard", "lilligant", "lillipup", "litwick", "mandibuzz", "maractus", "meloetta", "mienfoo",
                "mienshao", "minccino", "munna", "musharna", "oshawott", "palpitoad", "panpour", "pansage", "pansear", "patrat", "pawniard", "petilil",
                "pidove", "pignite", "purrloin", "reshiram", "reuniclus", "roggenrola", "rufflet", "samurott", "sandile", "sawk", "sawsbuck", "scolipede",
                "scrafty", "scraggy", "seismitoad", "serperior", "servine", "sewaddle", "shelmet", "sigilyph", "simipour", "simisage", "simisear", "snivy",
                "solosis", "stoutland", "stunfisk", "swadloon", "swanna", "swoobat", "tepig", "terrakion", "throh", "thundurus", "timburr", "tirtouga",
                "tornadus", "tranquill", "trubbish", "tympole", "tynamo", "unfezant", "vanillish", "vanillite", "vanilluxe", "venipede", "victini", "virizion",
                "volcarona", "vullaby", "watchog", "whimsicott", "whirlipede", "woobat", "yamask", "zebstrika", "zekrom", "zoroark", "zorua", "zweilous"
        )));
        pools.put("gen6.json", pool("gen6", List.of(
                "aegislash", "amaura", "aromatisse", "aurorus", "avalugg", "barbaracle", "bergmite", "binacle", "braixen", "bunnelby", "carbink", "chesnaught",
                "chespin", "clauncher", "clawitzer", "dedenne", "delphox", "diancie", "diggersby", "doublade", "dragalge", "espurr", "fennekin", "flabebe",
                "fletchinder", "fletchling", "floette", "florges", "froakie", "frogadier", "furfrou", "gogoat", "goodra", "goomy", "gourgeist", "greninja",
                "hawlucha", "heliolisk", "helioptile", "honedge", "hoopa", "inkay", "klefki", "litleo", "malamar", "meowstic", "noibat", "noivern",
                "pancham", "pangoro", "phantump", "pumpkaboo", "pyroar", "quilladin", "scatterbug", "skiddo", "skrelp", "sliggoo", "slurpuff", "spewpa",
                "spritzee", "swirlix", "sylveon", "talonflame", "trevenant", "tyrantrum", "tyrunt", "vivillon", "volcanion", "xerneas", "yveltal", "zygarde"
        )));
        pools.put("gen7.json", pool("gen7", List.of(
                "araquanid", "bewear", "blacephalon", "bounsweet", "brionne", "bruxish", "buzzwole", "celesteela", "charjabug", "comfey", "cosmoem", "cosmog",
                "crabominable", "crabrawler", "cutiefly", "dartrix", "decidueye", "dewpider", "dhelmise", "drampa", "fomantis", "golisopod", "grubbin", "gumshoos",
                "guzzlord", "hakamoo", "incineroar", "jangmoo", "kartana", "komala", "kommoo", "litten", "lunala", "lurantis", "lycanroc", "magearna",
                "mareanie", "marshadow", "mimikyu", "minior", "morelull", "mudbray", "mudsdale", "naganadel", "necrozma", "nihilego", "oranguru", "oricorio",
                "palossand", "passimian", "pheromosa", "pikipek", "poipole", "popplio", "primarina", "pyukumuku", "ribombee", "rockruff", "rowlet", "salandit",
                "salazzle", "sandygast", "shiinotic", "silvally", "solgaleo", "stakataka", "steenee", "stufful", "tapubulu", "tapufini", "tapukoko", "tapulele",
                "togedemaru", "torracat", "toucannon", "toxapex", "trumbeak", "tsareena", "turtonator", "typenull", "vikavolt", "wimpod", "wishiwashi", "xurkitree",
                "yungoos", "zeraora"
        )));
        pools.put("gen8.json", pool("gen8", List.of(
                "alcremie", "appletun", "applin", "arctovish", "arctozolt", "arrokuda", "barraskewda", "blipbug", "boltund", "calyrex", "carkol", "centiskorch",
                "chewtle", "cinderace", "clobbopus", "coalossal", "copperajah", "corviknight", "corvisquire", "cramorant", "cufant", "cursola", "dottler", "dracovish",
                "dracozolt", "dragapult", "drakloak", "drednaw", "dreepy", "drizzile", "dubwool", "duraludon", "eiscue", "eldegoss", "eternatus", "falinks",
                "flapple", "frosmoth", "glastrier", "gossifleur", "grapploct", "greedent", "grimmsnarl", "grookey", "hatenna", "hatterene", "hattrem", "impidimp",
                "indeedee", "inteleon", "kubfu", "milcery", "morgrem", "morpeko", "mrrime", "nickit", "obstagoon", "orbeetle", "perrserker", "pincurchin",
                "polteageist", "raboot", "regidrago", "regieleki", "rillaboom", "rolycoly", "rookidee", "runerigus", "sandaconda", "scorbunny", "silicobra", "sinistea",
                "sirfetchd", "sizzlipede", "skwovet", "snom", "sobble", "spectrier", "stonjourner", "thievul", "thwackey", "toxel", "toxtricity", "urshifu",
                "wooloo", "yamper", "zacian", "zamazenta", "zarude"
        )));
        pools.put("gen9.json", pool("gen9", List.of(
                "annihilape", "arboliva", "archaludon", "arctibax", "armarouge", "baxcalibur", "bellibolt", "bombirdier", "brambleghast", "bramblin", "brutebonnet", "capsakid",
                "ceruledge", "cetitan", "cetoddle", "charcadet", "chienpao", "chiyu", "clodsire", "crocalor", "cyclizar", "dachsbun", "dipplin", "dolliv",
                "dondozo", "dudunsparce", "espathra", "farigiraf", "fezandipiti", "fidough", "finizen", "flamigo", "flittle", "floragato", "fluttermane", "frigibax",
                "fuecoco", "garganacl", "gholdengo", "gimmighoul", "glimmet", "glimmora", "gougingfire", "grafaiai", "greattusk", "greavard", "houndstone", "hydrapple",
                "ironboulder", "ironbundle", "ironcrown", "ironhands", "ironjugulis", "ironleaves", "ironmoth", "ironthorns", "irontreads", "ironvaliant", "kilowattrel", "kingambit",
                "klawf", "koraidon", "lechonk", "lokix", "mabosstiff", "maschiff", "maushold", "meowscarada", "miraidon", "munkidori", "nacli", "naclstack",
                "nymble", "ogerpon", "oinkologne", "okidogi", "orthworm", "palafin", "pawmi", "pawmo", "pawmot", "pecharunt", "poltchageist", "quaquaval",
                "quaxly", "quaxwell", "rabsca", "ragingbolt", "rellor", "revavroom", "roaringmoon", "sandyshocks", "scovillain", "screamtail", "shroodle", "sinistcha",
                "skeledirge", "slitherwing", "smoliv", "spidops", "sprigatito", "squawkabilly", "tadbulb", "tandemaus", "tarountula", "tatsugiri", "terapagos", "tinglu",
                "tinkatink", "tinkaton", "tinkatuff", "toedscool", "toedscruel", "varoom", "veluza", "walkingwake", "wattrel", "wiglett", "wochien", "wugtrio"
        )));
        pools.put("legendary.json", pool("legendary", List.of(
                "articuno", "azelf", "calyrex", "chienpao", "chiyu", "cobalion", "cosmoem", "cosmog", "cresselia", "dialga", "entei", "eternatus",
                "fezandipiti", "giratina", "glastrier", "groudon", "heatran", "hooh", "koraidon", "kubfu", "kyogre", "kyurem", "landorus", "latias",
                "latios", "lugia", "lunala", "mesprit", "mewtwo", "miraidon", "moltres", "munkidori", "necrozma", "ogerpon", "okidogi", "palkia",
                "raikou", "rayquaza", "regice", "regidrago", "regieleki", "regigigas", "regirock", "registeel", "reshiram", "silvally", "solgaleo", "spectrier",
                "suicune", "tapubulu", "tapufini", "tapukoko", "tapulele", "terapagos", "terrakion", "thundurus", "tinglu", "tornadus", "typenull", "urshifu",
                "uxie", "virizion", "wochien", "xerneas", "yveltal", "zacian", "zamazenta", "zapdos", "zekrom", "zygarde"
        )));
        pools.put("mythical.json", pool("mythical", List.of(
                "arceus", "celebi", "darkrai", "deoxys", "diancie", "genesect", "hoopa", "jirachi", "keldeo", "magearna", "manaphy", "marshadow",
                "meloetta", "mew", "pecharunt", "phione", "shaymin", "victini", "volcanion", "zarude", "zeraora"
        )));
        pools.put("starter.json", pool("starter", List.of(
                "bulbasaur", "charmander", "chespin", "chikorita", "chimchar", "cyndaquil", "fennekin", "froakie", "fuecoco", "grookey", "litten", "mudkip",
                "oshawott", "piplup", "popplio", "quaxly", "rowlet", "scorbunny", "snivy", "sobble", "sprigatito", "squirtle", "tepig", "torchic",
                "totodile", "treecko", "turtwig"
        )));
        pools.put("pseudo_legendary.json", pool("pseudo_legendary", List.of(
                "baxcalibur",
                "dragapult",
                "dragonite",
                "garchomp",
                "goodra",
                "hydreigon",
                "kommoo",
                "metagross",
                "salamence",
                "tyranitar"
        )));
        pools.put("fossil.json", pool("fossil", List.of(
                "aerodactyl", "amaura", "anorith", "archen", "archeops", "armaldo", "aurorus", "bastiodon", "carracosta", "cradily", "cranidos", "kabuto",
                "kabutops", "lileep", "omanyte", "omastar", "rampardos", "shieldon", "tirtouga", "tyrantrum", "tyrunt"
        )));
        pools.put("paradox.json", pool("paradox", List.of(
                "brutebonnet", "fluttermane", "gougingfire", "greattusk", "ironboulder", "ironbundle", "ironcrown", "ironhands", "ironjugulis", "ironleaves", "ironmoth", "ironthorns",
                "irontreads", "ironvaliant", "ragingbolt", "roaringmoon", "sandyshocks", "screamtail", "slitherwing", "walkingwake"
        )));
        pools.put("ultra_beast.json", pool("ultra_beast", List.of(
                "blacephalon",
                "buzzwole",
                "celesteela",
                "guzzlord",
                "kartana",
                "naganadel",
                "nihilego",
                "pheromosa",
                "poipole",
                "stakataka",
                "xurkitree"
        )));
        pools.put("rare.json", pool("rare", List.of(
                "aerodactyl", "amaura", "anorith", "archen", "archeops", "armaldo", "aurorus", "bastiodon", "baxcalibur", "blacephalon", "brutebonnet", "bulbasaur",
                "buzzwole", "carracosta", "celesteela", "charmander", "chespin", "chikorita", "chimchar", "cradily", "cranidos", "cyndaquil", "dragapult", "dragonite",
                "fennekin", "fluttermane", "froakie", "fuecoco", "garchomp", "goodra", "gougingfire", "greattusk", "grookey", "guzzlord", "hydreigon", "ironboulder",
                "ironbundle", "ironcrown", "ironhands", "ironjugulis", "ironleaves", "ironmoth", "ironthorns", "irontreads", "ironvaliant", "kabuto", "kabutops", "kartana",
                "kommoo", "lileep", "litten", "metagross", "mudkip", "naganadel", "nihilego", "omanyte", "omastar", "oshawott", "pheromosa", "piplup",
                "poipole", "popplio", "quaxly", "ragingbolt", "rampardos", "roaringmoon", "rowlet", "salamence", "sandyshocks", "scorbunny", "screamtail", "shieldon",
                "slitherwing", "snivy", "sobble", "sprigatito", "squirtle", "stakataka", "tepig", "tirtouga", "torchic", "totodile", "treecko", "turtwig",
                "tyranitar", "tyrantrum", "tyrunt", "walkingwake", "xurkitree"
        )));
        return pools;
    }

    private static PokemonPoolRegistry.PokemonPool pool(String id, List<String> species) {
        PokemonPoolRegistry.PokemonPool pool = new PokemonPoolRegistry.PokemonPool();
        pool.id = id;
        pool.species = species;
        return pool;
    }
}

