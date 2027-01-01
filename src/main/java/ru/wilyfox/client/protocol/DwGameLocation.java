package ru.wilyfox.client.protocol;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

public record DwGameLocation(String id) {
    private static final Set<String> FISHING_SPOT_IDS = Set.of(
            "bay",
            "azurepond",
            "citycanal",
            "swamp",
            "ambergrot",
            "basalt",
            "netherval",
            "magma",
            "endwharf",
            "silence",
            "crystal"
    );

    private static final Map<String, String> LOCATION_NAMES = Map.ofEntries(
            Map.entry("spawn_overworld", "Spawn"),
            Map.entry("arena_overworld", "Arena"),
            Map.entry("library_overworld", "Library"),
            Map.entry("wand_overworld", "Spawn"),
            Map.entry("spawn_nether", "Nether Spawn"),
            Map.entry("arena_nether", "Nether Arena"),
            Map.entry("library_nether", "Nether Library"),
            Map.entry("wand_nether", "Nether Spawn"),
            Map.entry("spawn_end", "End Spawn"),
            Map.entry("arena_end", "End Arena"),
            Map.entry("library_end", "End Library"),
            Map.entry("wand_end", "End Spawn"),
            Map.entry("wand", "Spawn"),
            Map.entry("miner", "Spawn"),
            Map.entry("craft", "Spawn"),
            Map.entry("alchemy", "Alchemy"),
            Map.entry("alchemy_end", "Ender Alchemy"),
            Map.entry("nether_alchemy", "Nether Alchemy"),
            Map.entry("pvp", "PvP Arena"),
            Map.entry("market", "Market"),
            Map.entry("auction", "Auction"),
            Map.entry("duels", "Duels"),
            Map.entry("fish_1_overworld", "Fishing"),
            Map.entry("fish_2_overworld", "Fishing"),
            Map.entry("fish_nether", "Nether Fishing"),
            Map.entry("fish_end", "End Fishing"),
            Map.entry("mine", "Miner's"),
            Map.entry("clanarena", "Clan Arena"),
            Map.entry("clan_base", "Clan Base"),
            Map.entry("tower", "Tower"),
            Map.entry("temple_arena", "Cursed Temple")
    );

    private static final Map<String, String> FISHING_SPOT_NAMES = Map.ofEntries(
            Map.entry("bay", "Fishing Bay"),
            Map.entry("azurepond", "Azure Pond"),
            Map.entry("citycanal", "City Canals"),
            Map.entry("swamp", "Swamp"),
            Map.entry("ambergrot", "Amber Grotto"),
            Map.entry("basalt", "Basalt Crater"),
            Map.entry("netherval", "Nether Valley"),
            Map.entry("magma", "Magma Lagoon"),
            Map.entry("endwharf", "Ruined Pier"),
            Map.entry("silence", "Void Forest"),
            Map.entry("crystal", "Destroyer's Gorge")
    );

    private static final Map<String, String> DUNGEON_NAMES = Map.of(
            "pyramid", "Pyramid",
            "catacombs", "Catacombs",
            "forest", "Dense Forest",
            "nether", "Nether Depths"
    );

    private static final Map<String, String> PROCEDURAL_DUNGEON_NAMES = Map.of(
            "forest", "Forest",
            "camp", "Bandit Camp",
            "fort", "Fortress Ruins",
            "town", "Ender City"
    );

    private static final Set<String> SPAWN_IDS = Set.of(
            "spawn",
            "spawn_overworld",
            "spawn_nether",
            "spawn_end",
            "wand",
            "wand_overworld",
            "wand_nether",
            "wand_end",
            "miner",
            "craft"
    );

    public DwGameLocation {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Game location id must not be blank");
        }
        id = id.trim();
    }

    public String normalizedId() {
        return id.toLowerCase(Locale.ROOT);
    }

    public static Set<String> knownIds() {
        var ids = new java.util.TreeSet<>(LOCATION_NAMES.keySet());
        ids.addAll(FISHING_SPOT_IDS);
        DUNGEON_NAMES.keySet().forEach(id -> ids.add("dungeon_" + id));
        PROCEDURAL_DUNGEON_NAMES.keySet().forEach(id -> ids.add("procedural_dungeon_" + id));
        return java.util.Collections.unmodifiableSet(ids);
    }

    public boolean isEliteShaft() {
        return normalizedId().startsWith("shaft_elite");
    }

    public boolean isClanShaft() {
        return !isEliteShaft() && normalizedId().startsWith("shaft_clan");
    }

    public boolean isShaft() {
        return isEliteShaft() || isClanShaft() || normalizedId().startsWith("shaft");
    }

    public int shaftLevel() {
        if (!isShaft()) {
            return -1;
        }

        int separator = normalizedId().indexOf("shaft_");
        if (separator < 0) {
            return -1;
        }

        try {
            return Integer.parseInt(normalizedId().substring(separator + "shaft_".length()));
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    public boolean isBoss() {
        return normalizedId().startsWith("boss");
    }

    public String bossId() {
        if (!isBoss() || id.length() <= 4) {
            return null;
        }
        int idStart = 4;
        while (idStart < id.length()) {
            char separator = id.charAt(idStart);
            if (separator != '_' && separator != '-' && separator != ':' && separator != '/' && !Character.isWhitespace(separator)) {
                break;
            }
            idStart++;
        }
        return idStart < id.length() ? id.substring(idStart) : null;
    }

    public boolean isProceduralDungeon() {
        return normalizedId().startsWith("procedural_dungeon");
    }

    public boolean isDungeon() {
        return !isProceduralDungeon() && normalizedId().startsWith("dungeon");
    }

    public boolean isAnyDungeon() {
        return isDungeon() || isProceduralDungeon();
    }

    public String dungeonId() {
        String normalized = normalizedId();
        if (isDungeon()) {
            return normalized.startsWith("dungeon_") ? normalized.substring("dungeon_".length()) : normalized;
        }
        if (isProceduralDungeon()) {
            return normalized.startsWith("procedural_dungeon_")
                    ? normalized.substring("procedural_dungeon_".length())
                    : normalized;
        }
        return null;
    }

    public boolean isWarp() {
        return !isShaft() && !isBoss() && !isDungeon() && !isProceduralDungeon();
    }

    public boolean isFishing() {
        return isWarp() && FISHING_SPOT_IDS.contains(normalizedId());
    }

    public boolean isAlchemy() {
        return normalizedId().startsWith("alchemy") || normalizedId().equals("nether_alchemy");
    }

    public boolean isSiege() {
        return normalizedId().equals("siege");
    }

    public boolean isSpawn() {
        return SPAWN_IDS.contains(normalizedId());
    }

    public boolean isMine() {
        return isShaft() || normalizedId().equals("mine");
    }

    public String displayName() {
        if (isEliteShaft()) {
            return "Elite Shaft";
        }
        if (isClanShaft()) {
            return "Clan Shaft";
        }
        if (isShaft()) {
            int level = shaftLevel();
            return level >= 0 ? "Shaft lvl " + level : "Shaft";
        }
        if (isDungeon() || isProceduralDungeon()) {
            String dungeonId = dungeonId();
            Map<String, String> names = isProceduralDungeon() ? PROCEDURAL_DUNGEON_NAMES : DUNGEON_NAMES;
            return "Dungeon: " + names.getOrDefault(dungeonId, dungeonId != null ? dungeonId : id);
        }
        if (isFishing()) {
            return FISHING_SPOT_NAMES.getOrDefault(normalizedId(), id);
        }
        return LOCATION_NAMES.getOrDefault(normalizedId(), id);
    }
}
