package ru.wilyfox.client.hud.config;

import java.util.EnumSet;
import java.util.List;

public final class TimelineConfig {
    public static final List<Integer> HORIZONS = List.of(1, 3, 5, 10, 15, 30, 60);
    public enum Category {
        BOSSES("Boss respawns"), MINERS("Miner returns"), SELLERS("Sellers"),
        QUESTS("Hourly quests"), CREDITS("Daily credits"), ROULETTE("Roulette"),
        BOOSTERS("Boosters"), POTIONS("Active potions"), POTION_CD("Potion cooldowns"),
        DUNGEON_REWARDS("Dungeon rewards"), ABILITIES("Abilities"), WANDS("Wands"), HARPOON("Harpoon"), GOURMET("Gourmet"),
        MARKET("Trade chat"), COMBO("Combo expiry"), EFFECTS("Debuffs"), RUNES("Rune set swap");

        public final String label;
        Category(String label) { this.label = label; }
    }

    public int minutes = 10;
    private EnumSet<Category> hidden = defaults();

    private static EnumSet<Category> defaults() {
        return EnumSet.range(Category.ABILITIES, Category.RUNES);
    }

    public void sanitize() {
        if (!HORIZONS.contains(minutes)) minutes = 10;
        if (hidden == null) hidden = defaults();
    }

    public boolean shows(Category category) { return !hidden.contains(category); }
    public void setShown(Category category, boolean value) {
        if (value) hidden.remove(category);
        else hidden.add(category);
    }
}
