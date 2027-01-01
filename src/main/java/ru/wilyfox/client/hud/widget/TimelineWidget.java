package ru.wilyfox.client.hud.widget;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.wilyfox.client.ability.AbilityCooldownStore;
import ru.wilyfox.client.booster.BoosterStore;
import ru.wilyfox.client.boss.BossTimerFilter;
import ru.wilyfox.client.combo.ComboProgressStore;
import ru.wilyfox.client.effect.ActiveEffectStore;
import ru.wilyfox.client.hud.HudEditingScreen;
import ru.wilyfox.client.hud.config.ConfigManager;
import ru.wilyfox.client.hud.config.WidgetCatalog;
import ru.wilyfox.client.hud.internal.WidgetRenderScope;
import ru.wilyfox.client.hud.layer.HudLayer;
import ru.wilyfox.client.miner.ActiveMinersStore;
import ru.wilyfox.client.potion.PotionStore;
import ru.wilyfox.client.protocol.DiamondWorldProtocolClient;
import ru.wilyfox.client.resource.AccountRewardTimerTracker;
import ru.wilyfox.client.rune.RuneSetCooldownStore;
import ru.wilyfox.client.seller.SellerCooldownStore;
import ru.wilyfox.client.wand.WandCooldownTracker;

import static ru.wilyfox.client.hud.config.TimelineConfig.Category.*;
import static ru.wilyfox.client.hud.widget.TimelineLayout.*;
import static ru.wilyfox.client.hud.widget.WidgetTheme.*;

public final class TimelineWidget extends AbstractWidget {
    private static final int LEFT = 14, WIDTH = TRACK + 2 * LEFT, AXIS = 30;
    private final BossHudWidget bosses;
    private final BoosterStore boosters;
    private final PotionStore potions;
    private final ActiveMinersStore miners;
    private final SellerCooldownStore sellers;
    private final AbilityCooldownStore abilities;
    private final WandCooldownTracker wands;
    private final ComboProgressStore combo;
    private final ActiveEffectStore effects;
    private final List<Event> events = new ArrayList<>();
    private final List<Span> spans = new ArrayList<>();
    private long horizon = 600_000L;
    private int[] centers = {};
    private int[] marks = {};
    private int refresh;
    private boolean wasEditing;

    private record Event(long ms, ItemStack icon, String fallback, boolean approximate) {}
    private record Span(long ms, ItemStack icon, String fallback, boolean potion) {}

    public TimelineWidget(BossHudWidget bosses, BoosterStore boosters, PotionStore potions,
                          ActiveMinersStore miners, SellerCooldownStore sellers, AbilityCooldownStore abilities,
                          WandCooldownTracker wands, ComboProgressStore combo, ActiveEffectStore effects) {
        super(0, 10, HudLayer.CONTENT);
        this.bosses = bosses;
        this.boosters = boosters;
        this.potions = potions;
        this.miners = miners;
        this.sellers = sellers;
        this.abilities = abilities;
        this.wands = wands;
        this.combo = combo;
        this.effects = effects;
    }

    private void event(long ms, Item icon, String fallback, boolean approximate) {
        if (ms > 0 && ms <= horizon) event(ms, icon.getDefaultInstance(), fallback, approximate);
    }

    private void event(long ms, ItemStack icon, String fallback, boolean approximate) {
        if (ms > 0 && ms <= horizon)
            events.add(new Event(ms, icon == null || icon.isEmpty() ? Items.CLOCK.getDefaultInstance() : icon, fallback, approximate));
    }

    public void tick(Minecraft client) {
        if (client.player == null || !isInLayout()) {
            events.clear();
            spans.clear();
            if (centers.length != 0) centers = marks = new int[0];
            wasEditing = false;
            refresh = 0;
            return;
        }
        boolean editing = client.gui.screen() instanceof HudEditingScreen;
        if (!editing && !wasEditing && refresh > 0) { refresh--; return; }
        refresh = 3;
        events.clear();
        spans.clear();
        var config = ConfigManager.get();
        var filter = config.timeline;
        horizon = filter.minutes * 60_000L;
        long now = System.currentTimeMillis();
        if (filter.shows(DUNGEON_REWARDS)) {
            for (var reward : DiamondWorldProtocolClient.worldData().rewards())
                event(reward.expiresAt() - now, Items.BUNDLE, "Dr", false);
        }
        if (filter.shows(BOSSES)) {
            int level = DiamondWorldProtocolClient.getCurrentLevel();
            for (var boss : bosses.timerSource()) {
                long ms = boss.getRespawnAt() - now;
                if (ms <= 0 || ms > horizon || !BossTimerFilter.accepts(boss, level)) continue;
                event(ms, bosses.resolveIcon(boss, DiamondWorldProtocolClient.getBossIconByLevel(boss.getLevel())), "B", boss.getId() == null);
            }
        }
        if (filter.shows(MINERS)) {
            for (var miner : miners.getAll())
                if (miner.isInTravel()) event(miner.remainingMillis(), miner.icon(), "M", false);
        }
        if (filter.shows(SELLERS)) {
            for (var seller : sellers.getEntries()) event(seller.remainingMillis(), Items.EMERALD, "S", true);
        }
        if (filter.shows(QUESTS)) {
            for (var quest : DiamondWorldProtocolClient.getHourlyQuestProgress().values())
                event(quest.expiresAtMillis() - now, Items.WRITABLE_BOOK, "Q", false);
        }
        var rewards = AccountRewardTimerTracker.INSTANCE;
        if (filter.shows(CREDITS)) {
            var credits = rewards.currentCredits();
            if (credits != null) event(credits.endsAt() - now, Items.CHEST, "C", true);
        }
        if (filter.shows(ROULETTE)) {
            var wheel = rewards.current();
            if (wheel != null) event(wheel.endsAt() - now, Items.SUNFLOWER, "R", true);
        }
        if (filter.shows(BOOSTERS)) {
            for (var kind : BoosterStore.Kind.values()) {
                if (!config.boosters.shows(kind)) continue;
                for (var entry : boosters.getSnapshot(kind).entries()) {
                    long ms = entry.remainingMillis();
                    if (ms > 0) spans.add(new Span(ms, boosterIcon(kind).getDefaultInstance(), boosterCode(kind), false));
                }
            }
        }
        if (filter.shows(POTIONS)) {
            for (var potion : potions.getCurrentlyActiveEntries())
                spans.add(new Span(potion.remainingMillis(), potion.icon(), "P", true));
        }
        if (filter.shows(POTION_CD)) {
            long grace = Math.max(0, config.potionTimers.belowZeroSeconds) * 1000L;
            for (var cd : potions.getCooldownEntries(grace)) event(cd.remainingMillis(), cd.icon(), "P", false);
        }
        if (filter.shows(ABILITIES) || filter.shows(GOURMET)) {
            for (var ability : abilities.getActiveEntries()) {
                boolean gourmet = "gourmetcd".equals(ability.id());
                if (filter.shows(gourmet ? GOURMET : ABILITIES))
                    event(ability.remainingMillis(), gourmet ? Items.GOLDEN_CARROT : Items.NETHER_STAR, gourmet ? "G" : "A", !gourmet);
            }
        }
        if (filter.shows(WANDS) || filter.shows(HARPOON)) {
            for (var wand : wands.getActiveEntries(true)) {
                if (filter.shows("special|harpooncd".equals(wand.key()) ? HARPOON : WANDS))
                    event(wand.endsAt() - now, wand.stack(), wand.key().startsWith("special|") ? "H" : "W", wand.key().startsWith("wind|"));
            }
        }
        if (filter.shows(MARKET)) event(DiamondWorldProtocolClient.getMarketCooldownEndsAt() - now, Items.PAPER, "T", false);
        if (filter.shows(COMBO)) event(combo.getSnapshot().expiryTimestamp() - now, Items.FIRE_CHARGE, "Co", true);
        if (filter.shows(EFFECTS)) {
            for (var effect : effects.getActiveEntries()) event(effect.remainingMillis(), Items.SPIDER_EYE, "D", true);
        }
        if (filter.shows(RUNES)) event(RuneSetCooldownStore.getRemainingMillis(), Items.ENCHANTED_BOOK, "Ru", true);

        wasEditing = editing;
        events.sort(Comparator.comparingLong(Event::ms));
        marks = new int[Math.min(CAPACITY, events.size())];
        for (int i = 0; i < marks.length; i++) marks[i] = mark(events.get(i).ms, horizon);
        centers = centers(marks);
    }

    private static String boosterCode(BoosterStore.Kind kind) {
        return switch (kind) {
            case SHARD -> "Sh";
            case MONEY -> "Mo";
            case SHAFT -> "Mi";
            case CRAFT -> "Cr";
            case NIBBLE -> "Ni";
            case TREASURE -> "Tr";
        };
    }

    private static Item boosterIcon(BoosterStore.Kind kind) {
        return switch (kind) {
            case SHARD -> Items.AMETHYST_SHARD;
            case MONEY -> Items.GOLD_INGOT;
            case SHAFT -> Items.IRON_PICKAXE;
            case CRAFT -> Items.CRAFTING_TABLE;
            case NIBBLE -> Items.FISHING_ROD;
            case TREASURE -> Items.ENDER_CHEST;
        };
    }

    @Override public String getDisplayName() { return WidgetCatalog.TIMELINE.title(); }
    @Override public boolean isVisible() {
        return isInLayout() && (!events.isEmpty() || !spans.isEmpty() || Minecraft.getInstance().gui.screen() instanceof HudEditingScreen);
    }
    private float fittedScale() {
        var window = Minecraft.getInstance().getWindow();
        return Math.min(scale, Math.min(window.getGuiScaledWidth() / (float) WIDTH,
                window.getGuiScaledHeight() / (float) panelHeight()));
    }
    @Override public int getWidth() { return Math.round(WIDTH * fittedScale()); }
    @Override public int getHeight() { return Math.round(panelHeight() * fittedScale()); }
    private int panelHeight() { return 49 + 12 * spans.size(); }

    @Override public void render(GuiGraphicsExtractor g, DeltaTracker tick) {
        if (!isVisible()) return;
        g.pose().pushMatrix();
        try {
            g.pose().translate(startX, startY);
            float size = fittedScale();
            g.pose().scale(size, size);
            boolean lightweight = ConfigManager.get().render.lightweightHud;
            HudSurface.drawPanel(g, WIDTH, panelHeight());
            var font = Minecraft.getInstance().font;
            int minutes = (int) (horizon / 60_000L);
            int steps = switch (minutes) {
                case 1, 30, 60 -> 6;
                case 3 -> 3;
                case 5, 15 -> 5;
                default -> 10;
            };
            g.fill(LEFT, AXIS, LEFT+TRACK+1, AXIS+1, TEXT_PRIMARY);
            for (int i = 0; i <= steps; i++) {
                int cx = LEFT + Math.round(TRACK * i / (float) steps);
                int seconds = minutes * 60 * i / steps;
                String label = i == 0 ? "Now" : seconds % 60 == 0 ? seconds / 60 + "m" : seconds + "s";
                g.fill(cx, AXIS, cx+1, AXIS+4, TEXT_PRIMARY);
                g.text(font, label, cx-font.width(label)/2, AXIS+6, i == 0 ? TEXT_ACCENT : TEXT_PRIMARY);
            }
            if (events.isEmpty() && spans.isEmpty()) g.text(font, "Timeline", LEFT, 10, TITLE);
            for (int i = 0; i < centers.length; i++) {
                int cx = centers[i] + LEFT, px = marks[i] + LEFT;
                var event = events.get(i);
                if (i == CAPACITY-1 && events.size() > CAPACITY) {
                    String count = "+" + (events.size() - i);
                    g.text(font, count, cx-font.width(count)/2, 10, TEXT_ACCENT);
                } else {
                    try (var opacity = WidgetRenderScope.fade(event.approximate ? .5f : 1f)) {
                        if (lightweight) g.text(font, event.fallback, cx-font.width(event.fallback)/2, 10, TEXT_PRIMARY);
                        else g.item(event.icon, cx-8, 5);
                    }
                }
                g.fill(cx, 22, cx+1, 25, TEXT_ACCENT);
                g.fill(Math.min(cx, px), 24, Math.max(cx, px)+1, 25, TEXT_ACCENT);
                g.fill(px, 25, px+1, AXIS+1, TEXT_ACCENT);
            }
            int y = 50;
            for (var span : spans) {
                int end = LEFT + mark(span.ms, horizon);
                int color = span.potion ? STATUS_INFO : BAR_FILL;
                g.fill(LEFT, y, end, y+2, color);
                if (span.ms <= horizon) g.fill(end-1, y-2, end+1, y+4, color);
                g.pose().pushMatrix();
                g.pose().translate(end+2, y-5);
                g.pose().scale(.75f, .75f);
                if (lightweight) g.text(font, span.fallback, 0, 3, TEXT_PRIMARY);
                else g.item(span.icon, 0, 0);
                g.pose().popMatrix();
                y += 12;
            }
        } finally {
            g.pose().popMatrix();
        }
    }
}
