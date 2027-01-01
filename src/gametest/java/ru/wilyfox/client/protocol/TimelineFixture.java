package ru.wilyfox.client.protocol;

import java.util.*;
import ru.wilyfox.client.Client;
import ru.wilyfox.client.hud.HudEditingScreen;
import ru.wilyfox.client.booster.BoosterStore;
import ru.wilyfox.client.miner.ActiveMinerInfo;
import static ru.wilyfox.client.hud.config.TimelineConfig.Category.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import ru.wilyfox.client.hud.config.*;
import ru.wilyfox.client.hud.widget.*;
import static ru.wilyfox.client.hud.widget.WidgetTheme.*;
import ru.wilyfox.client.hud.internal.WidgetRenderScope;

/** Static rotation samples. No network traffic or changes to the runtime HUD. */
public final class TimelineFixture implements FabricClientGameTest {
    private record Event(int seconds, Item item, String name, boolean approximate) {
        Event(int seconds, Item item, String name) { this(seconds, item, name, false); }
    }
    private record Span(int seconds, String name, int color, Item icon) {}
    private static final int WIDTH = 508, LEFT = 14, TRACK = WIDTH - 2*LEFT;
    private static int x(int sec) { return LEFT + Math.round(TRACK * sec / 600f); }
    private static String time(int sec) { return "%d:%02d".formatted(sec/60, sec%60); }

    private static final class Preview extends Screen {
        final List<Event> events;
        final List<Span> spans;
        final boolean compact;
        Preview(int scene) {
            super(Component.empty());
            compact = scene>=3;
            if (scene >= 5) {
                boolean dense = scene == 6;
                events = List.of(
                    new Event(42, Items.ZOMBIE_HEAD, "Boss"),
                    new Event(118, Items.CHEST, "Daily credits", true),
                    new Event(185, Items.WITHER_SKELETON_SKULL, "Boss"),
                    new Event(dense ? 189 : 248, Items.DIAMOND_PICKAXE, "Miner returns"),
                    new Event(dense ? 193 : 315, Items.CREEPER_HEAD, "Boss"),
                    new Event(378, Items.GOLDEN_PICKAXE, "Miner returns"),
                    new Event(456, Items.SUNFLOWER, "Roulette", true),
                    new Event(545, Items.WRITABLE_BOOK, "Hourly quest"));
                spans = List.of(
                    new Span(dense ? 191 : 267, "Money", BAR_FILL, Items.GOLD_INGOT),
                    new Span(346, "Shards", BAR_FILL, Items.AMETHYST_SHARD),
                    new Span(506, "Shaft", BAR_FILL, Items.IRON_PICKAXE),
                    new Span(155, "Potion", STATUS_INFO, Items.POTION),
                    new Span(407, "Potion", STATUS_INFO, Items.SPLASH_POTION));
                return;
            }
            boolean crowded = scene != 0 && scene != 3;
            events = List.of(
                new Event(55, Items.GOLDEN_PICKAXE, "Mine reset"),
                new Event(185, Items.WITHER_SKELETON_SKULL, "Boss"),
                new Event(scene==2 ? 185 : crowded ? 189 : 315, Items.TNT, "Raid mine"),
                new Event(crowded ? 193 : 428, Items.DIAMOND_PICKAXE, "Miner returns"),
                new Event(crowded ? 382 : 548, Items.CHEST, "Daily credits", true));
            spans = List.of(new Span(crowded ? 191 : 267, "Money x2", BAR_FILL, Items.GOLD_INGOT),
                            new Span(407, "Potion", STATUS_INFO, Items.POTION));
        }
        @Override public boolean isPauseScreen() { return false; }
        @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float dt) {}
        private static final int COMPACT_TRACK = 320;
        private static int mark(int sec) { return LEFT + Math.round(COMPACT_TRACK * sec / 600f); }

        // Spread colliding icons symmetrically while keeping the time marks fixed.
        private int[] centers() {
            int[] result = new int[events.size()];
            int gap = 20;
            // Subtract the required gap, then pool adjacent out-of-order groups.
            // This minimizes total squared displacement, including at the edges.
            int[] sums = new int[result.length], sizes = new int[result.length];
            int groups = 0;
            for (int i=0;i<events.size();i++) {
                sums[groups] = mark(events.get(i).seconds) - i*gap;
                sizes[groups++] = 1;
                while (groups>1 && sums[groups-2]*sizes[groups-1] > sums[groups-1]*sizes[groups-2]) {
                    groups--;
                    sums[groups-1] += sums[groups];
                    sizes[groups-1] += sizes[groups];
                }
            }
            int limit = LEFT+COMPACT_TRACK-(result.length-1)*gap;
            int index=0;
            for (int i=0;i<groups;i++) {
                int base = Math.clamp(Math.round((float)sums[i]/sizes[i]), LEFT, limit);
                for (int j=0;j<sizes[i];j++) {
                    result[index] = base+index*gap;
                    index++;
                }
            }
            for (int i=1;i<result.length;i++)
                if (result[i]-result[i-1]<gap) throw new AssertionError("Overlapping event icons");
            return result;
        }

        private void compactHud(GuiGraphicsExtractor g) {
            int w=COMPACT_TRACK+2*LEFT, axis=30;
            int[] icons=centers();
            g.pose().pushMatrix();
            try {
                g.pose().translate((width-w)/2,14);
                HudSurface.drawPanel(g,w,48+12*spans.size());
                g.fill(LEFT,axis,mark(600)+1,axis+1,TEXT_PRIMARY);
                for (int i=0;i<=10;i++) {
                    int cx=mark(i*60);
                    g.fill(cx,axis,cx+1,axis+4,TEXT_PRIMARY);
                    String label=i==0 ? "Now" : i+"m";
                    g.text(font,label,cx-font.width(label)/2,axis+6,i==0 ? TEXT_ACCENT : TEXT_PRIMARY);
                }
                for (int i=0;i<icons.length;i++) {
                    var event=events.get(i);
                    int cx=icons[i], px=mark(event.seconds);
                    try (var opacity = WidgetRenderScope.fade(event.approximate ? .50f : 1f)) {
                        g.item(event.item.getDefaultInstance(),cx-8,5);
                    }
                    g.fill(cx,22,cx+1,25,TEXT_ACCENT);
                    g.fill(Math.min(cx,px),24,Math.max(cx,px)+1,25,TEXT_ACCENT);
                    g.fill(px,25,px+1,axis+1,TEXT_ACCENT);
                }
                int y=50;
                for (var span:spans) {
                    int end=mark(span.seconds);
                    g.fill(LEFT,y,end,y+2,span.color);
                    g.fill(end-1,y-2,end+1,y+4,span.color);
                    g.pose().pushMatrix();
                    g.pose().translate(end+3,y-5);
                    g.pose().scale(.75f,.75f);
                    g.item(span.icon.getDefaultInstance(),0,0);
                    g.pose().popMatrix();
                    y+=12;
                }
            } finally { g.pose().popMatrix(); }
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
            if (compact) { compactHud(g); return; }
            var groups = new ArrayList<List<Event>>();
            int edge = -1;
            for (var event : events) {
                int w = labelWidth(event);
                int start = Math.clamp(x(event.seconds)-w/2, 6, WIDTH-6-w);
                if (start >= edge) groups.add(new ArrayList<>());
                var group = groups.getLast();
                group.add(event);
                edge = labelStart(group) + groupWidth(group) + 6;
            }
            int depth = groups.stream().mapToInt(this::groupHeight).max().orElseThrow();
            int top = WidgetUtils.showWidgetTitles() ? 22 : 9;
            int axis = top + depth + 4;
            g.pose().pushMatrix();
            try {
                g.pose().translate((width-WIDTH)/2, 14);
                HudSurface.drawPanel(g, WIDTH, axis+20+spans.size()*13+5);
                if (WidgetUtils.showWidgetTitles()) {
                    g.text(font,"Timeline",9,6,TITLE);
                    String summary = "Next 10 min";
                    g.text(font,summary,WIDTH-9-font.width(summary),6,TEXT_PRIMARY);
                }
                g.fill(LEFT,axis,LEFT+TRACK+1,axis+1,TEXT_PRIMARY);
                for (int i=0;i<=10;i++) {
                    int cx=x(i*60);
                    g.fill(cx,axis-1,cx+1,axis+4,i==0 ? TEXT_ACCENT : TEXT_PRIMARY);
                    String label=i==0 ? "Now" : i+"m";
                    g.text(font,label,cx-font.width(label)/2,axis+7,i==0 ? TEXT_ACCENT : TEXT_PRIMARY);
                }
                for (var group:groups) {
                    int cx=labelStart(group);
                    int y=axis-groupHeight(group)-4;
                    for (var e:group) {
                        g.item(e.item.getDefaultInstance(),cx,y+1);
                        if (group.size()>1) {
                            g.text(font,e.name,cx+20,y+5,TEXT_SOFT);
                            g.text(font,time(e.seconds),cx+groupWidth(group)-font.width(time(e.seconds)),y+5,TEXT_ACCENT);
                        } else {
                            g.text(font,e.name,cx+20,y,TEXT_SOFT);
                            g.text(font,time(e.seconds),cx+20,y+10,TEXT_ACCENT);
                        }
                        int px=x(e.seconds);
                        g.fill(px,axis-3,px+1,axis+2,TEXT_ACCENT);
                        y+=17;
                    }
                    int first=x(group.getFirst().seconds), last=x(group.getLast().seconds);
                    g.fill(first,axis-6,last+1,axis-5,TEXT_ACCENT);
                    for (var e:group) g.fill(x(e.seconds),axis-5,x(e.seconds)+1,axis-2,TEXT_ACCENT);
                }
                int y=axis+21;
                for (var span:spans) {
                    int end=x(span.seconds);
                    g.fill(LEFT,y+2,end,y+5,span.color);
                    g.fill(end-1,y,end+1,y+7,span.color);
                    g.text(font,span.name+"  "+time(span.seconds),end+6,y,TEXT_SOFT);
                    y+=13;
                }
            } finally { g.pose().popMatrix(); }
        }
        int labelWidth(Event e) { return font.width(e.name)+20; }
        int groupHeight(List<Event> group) { return group.size()==1 ? 21 : group.size()*17; }
        int groupWidth(List<Event> group) {
            return group.stream().mapToInt(this::labelWidth).max().orElseThrow()
                    + (group.size()>1 ? 9+font.width("0:00") : 0);
        }
        int labelStart(List<Event> group) {
            int w=groupWidth(group);
            return Math.clamp((x(group.getFirst().seconds)+x(group.getLast().seconds)-w)/2,6,WIDTH-6-w);
        }
    }

    private static ProtocolState state() {
        try {
            var field = DiamondWorldProtocolClient.class.getDeclaredField("STATE");
            field.setAccessible(true);
            return (ProtocolState) field.get(null);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static void populateLive() {
        var config = ConfigManager.get();
        config.timeline = new TimelineConfig();
        config.boosters = new BoostersConfig();
        config.bossWidget = new BossWidgetConfig();
        config.render.lightweightHud = false;
        config.widgetLayouts.clear();
        config.mainLayout.widgets.clear();
        config.mainLayout.widgets.add(WidgetCatalog.TIMELINE.key());
        ConfigManager.layoutChanged();
        var state = state();
        long now = System.currentTimeMillis();
        state.bossRepository.upsertProtocol("fixture1", "First", now+185000L, 15);
        state.bossRepository.upsertProtocol("fixture2", "Second", now+193000L, 25);
        state.activeMinersStore.replace(List.of(new ActiveMinerInfo(Items.DIAMOND_PICKAXE.getDefaultInstance(),
                15, "MINER", 0, "Gold", "IN_TRAVEL", now+189000L, System.nanoTime(), 189000L)));
        state.sellerCooldownStore.replace(List.of(new DwSellerEntry("gold", "Gold", 54000L)));
        state.hourlyQuestProgress = Map.of(1, new DwHourlyQuestProgress(1, 0, now+545000L));
        state.potionStore.applyUpdate(List.of(new DwPotionTimerEntry(1, 155000L, 90),
                new DwPotionTimerEntry(2, 407000L, 100)));
        state.boosterStore.replaceAll(Map.of(
                BoosterStore.Kind.MONEY, List.of(new BoosterStore.ProtocolEntry(2, 191000L)),
                BoosterStore.Kind.SHARD, List.of(new BoosterStore.ProtocolEntry(1.5, 346000L)),
                BoosterStore.Kind.SHAFT, List.of(new BoosterStore.ProtocolEntry(2, 506000L))));
    }

    private static void checkLive(TimelineWidget widget, int expected, int rows) {
        try {
            var field = TimelineWidget.class.getDeclaredField("events");
            field.setAccessible(true);
            int size = ((List<?>)field.get(widget)).size();
            if (size != expected || widget.getHeight() != 49+12*rows || !widget.isVisible())
                throw new AssertionError("Timeline events=" + size + " height=" + widget.getHeight());
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static void liveHud(ClientGameTestContext context) {
        var renderer = Client.getInstance().getHudRenderer();
        var widget = context.computeOnClient(c -> (TimelineWidget) renderer.getWidgets().stream()
                .filter(TimelineWidget.class::isInstance).findFirst().orElseThrow());
        context.runOnClient(c -> populateLive());
        context.waitTicks(10);
        context.runOnClient(c -> checkLive(widget, 5, 5));
        context.takeScreenshot("timeline-live");
        context.runOnClient(c -> {
            var config = ConfigManager.get();
            config.timeline.minutes = 5;
            config.timeline.setShown(SELLERS, false);
            config.timeline.setShown(POTIONS, false);
            config.bossWidget.minLevel = 20;
            config.boosters.setShown(BoosterStore.Kind.SHAFT, false);
        });
        context.waitTicks(8);
        context.runOnClient(c -> checkLive(widget, 2, 2));
        context.takeScreenshot("timeline-live-filtered");
        context.runOnClient(c -> {
            c.gui.setScreen(new HudEditingScreen(renderer));
            renderer.setEditing(true);
        });
        context.waitTicks(5);
        context.runOnClient(c -> {
            if (!renderer.openWidgetSettings(widget)) throw new AssertionError("Timeline settings unavailable");
        });
        context.waitTicks(6);
        context.runOnClient(c -> renderer.onMouseScrolled(c.gui.screen().width/2, c.gui.screen().height/2, -5, false, false));
        context.waitTicks(6);
        context.takeScreenshot("timeline-settings");
        context.setScreen(() -> null);
        context.runOnClient(c -> {
            var cfg = ConfigManager.get();
            cfg.render.lightweightHud = true;
            var deadlines = new HashMap<Integer, DwHourlyQuestProgress>();
            for (int i=0; i<24; i++)
                deadlines.put(i, new DwHourlyQuestProgress(i, 0, System.currentTimeMillis()+90000L));
            state().hourlyQuestProgress = deadlines;
        });
        context.waitTicks(8);
        context.runOnClient(c -> {
            checkLive(widget, 26, 2);
            for (var category : TimelineConfig.Category.values())
                ConfigManager.get().timeline.setShown(category, false);
        });
        context.waitTicks(8);
        context.runOnClient(c -> {
            if (widget.isVisible()) throw new AssertionError("Empty timeline must hide");
        });
    }

    @Override public void runTest(ClientGameTestContext context) {
        var original=context.computeOnClient(c -> ConfigManager.snapshot());
        int scale=context.computeOnClient(c -> c.options.guiScale().get());
        int width=context.computeOnClient(c -> c.getWindow().getScreenWidth());
        int height=context.computeOnClient(c -> c.getWindow().getScreenHeight());
        try (var world=context.worldBuilder().create()) {
            context.runOnClient(c -> {
                c.options.guiScale().set(2);
                c.getWindow().setWindowed(1180,664);
                c.resizeGui();
                ConfigManager.get().mainLayout.widgets.clear();
                ConfigManager.layoutChanged();
            });
            context.waitTicks(12);
            for (int i=0;i<7;i++) {
                int scene=i;
                context.runOnClient(c -> {
                    c.player.setXRot(31);
                    ConfigManager.get().theme.preset=scene==2 ? ThemePreset.WILD_FOX : ThemePreset.SWAMP_FROG;
                    ConfigManager.get().render.unclutterWidgets=scene==2;
                    WidgetTheme.syncConfiguredTheme();
                    c.gui.setScreen(new Preview(scene));
                });
                context.waitTicks(7);
                context.takeScreenshot(List.of("timeline-normal","timeline-close","timeline-fox","timeline-compact","timeline-compact-close","timeline-rotation","timeline-rotation-close").get(i));
            }
            context.setScreen(() -> null);
            liveHud(context);
        } finally {
            context.runOnClient(c -> {
                ConfigManager.restoreSnapshot(original);
                WidgetTheme.syncConfiguredTheme();
                c.options.guiScale().set(scale);
                c.getWindow().setWindowed(width,height);
                c.resizeGui();
            });
        }
    }
}
