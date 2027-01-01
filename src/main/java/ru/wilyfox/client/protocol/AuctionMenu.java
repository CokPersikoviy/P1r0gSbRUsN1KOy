package ru.wilyfox.client.protocol;

import ru.wilyfox.client.hud.config.WidgetChrome;
import ru.wilyfox.client.hud.widget.HudBlur;
import ru.wilyfox.client.hud.widget.HudSurface;
import ru.wilyfox.client.hud.widget.WidgetTheme;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import static ru.wilyfox.client.protocol.AuctionPrices.amount;
import java.util.*;

import static ru.wilyfox.client.protocol.DwAuction.*;

/** Client-thread state for the open DiamondWorld auction container. */
public final class AuctionMenu {
    private static final int WIDTH = 184, HEIGHT = 178;
    private static final String[] PERIODS = {"Day", "Week", "Month", "Season"};
    private static Screen owner;
    private static Chart chart, incoming;
    private static long incomingAt, deadline, nextSend;
    private static UUID waiting;
    private static Period requested;
    private static boolean list, open;
    private static String status = "";

    private AuctionMenu() {}

    static void reset() {
        owner = null;
        incoming = chart = null;
        plot = null;
        waiting = null;
        nextSend = 0;
        status = "";
        open = list = false;
    }

    public static boolean panelOpen() {
        return open && owner != null && owner == Minecraft.getInstance().gui.screen();
    }

    public static void close(Screen screen) {
        if (owner == screen) {
            owner = null;
            plot = null;
            chart = null;
            waiting = null;
            open = false;
        }
    }

    static boolean receive(byte[] body) {
        try {
            Chart result = chart(body);
            if (result.request() != null) {
                if (!result.request().equals(waiting) || requested != result.period()
                        || owner != Minecraft.getInstance().gui.screen()) return true;
                waiting = null;
                status = "";
                chart = result;
            } else if (result.period() == Period.NONE) {
                reset();
            } else {
                // Initial chart may precede the container-open packet.
                incoming = result;
                incomingAt = System.currentTimeMillis();
            }
            return true;
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            return false;
        }
    }

    private static boolean attach(Screen screen) {
        if (!(screen instanceof ContainerScreen)) return false;
        if (owner != screen || incoming != null) {
            if (!ProtocolTransport.isDiamondWorldConnection(Minecraft.getInstance())) return false;
            long now = System.currentTimeMillis();
            if (incoming != null && now - incomingAt > 500) incoming = null;
            String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
            if (incoming == null && !title.contains("аукцион") && !title.contains("auction"))
                return false;
            owner = screen;
            waiting = null;
            chart = incoming;
            incoming = null;
            list = false;
            open = chart != null && screen.width >= 560;
            status = "";
            AuctionPrices.tracked();
        }
        if (waiting != null && System.currentTimeMillis() > deadline) {
            waiting = null;
            status = "No response. Try again";
        }
        return true;
    }

    private static void send(Period period) {
        long now = System.currentTimeMillis();
        if (now < nextSend) return;
        nextSend = now + 400;
        requested = period;
        waiting = UUID.randomUUID();
        deadline = now + 5000;
        status = "Loading…";
        try {
            byte[] data = history(waiting, period);
            ClientPlayNetworking.send(new DwEvoPlusPayload(data));
        } catch (RuntimeException e) {
            waiting = null;
            status = "Request unavailable";
        }
    }

    private static int left(Screen screen) { return screen.width - WIDTH - 4; }
    private static int top(Screen screen) { return (screen.height - HEIGHT) / 2; }

    public static boolean covers(Screen screen, double mx, double my) {
        if (screen != owner) return false;
        double x = mx - left(screen), y = my - top(screen);
        return x >= (open ? 0 : WIDTH-56) && x < WIDTH && y >= 0 && y < (open ? HEIGHT : 16);
    }

    public static boolean click(Screen screen, double mx, double my, int button) {
        if (!covers(screen, mx, my)) return false;
        double x = mx - left(screen), y = my - top(screen);
        if (!open) {
            if (button == 0) open = true;
            return true;
        }
        if (button != 0) return true;
        if (y < 18) {
            if (x >= 164) open = false;
            else {
                list = x >= 83;
                waiting = null;
                status = "";
            }
        } else if (list) {
            var tracked = AuctionPrices.tracked();
            int row = (int) ((y - 20) / 12);
            if (y >= 20 && x >= 164 && row < tracked.size()) {
                status = AuctionPrices.toggle(new ArrayList<>(tracked.keySet()).get(row), null);
            } else if (y >= 157 && !tracked.isEmpty()) {
                status = "Clear all?".equals(status) ? AuctionPrices.toggle(null, null) : "Clear all?";
            }
        } else if (y >= 35 && y < 52) {
            send(Period.values()[1 + (int) (x / 46)]);
        } else if (y >= 157 && chart != null && validId(chart.itemId())) {
            status = AuctionPrices.toggle(chart.itemId(), chart.name());
        }
        return true;
    }

    public static void render(Screen screen, GuiGraphicsExtractor g, int mx, int my) {
        if (!attach(screen)) return;
        int x = left(screen), y = top(screen);
        if (!open) {
            button(g, x + WIDTH - 56, y, 56, "Prices", false);
            return;
        }
        HudBlur.beginFrame(g);
        HudSurface.drawPanel(g, x, y, WIDTH, HEIGHT, WidgetChrome.FROST, HudSurface.nativeRenderer(), true);
        var tracked = AuctionPrices.tracked();
        button(g, x, y, 83, "History", !list);
        button(g, x + 83, y, 81, "Watchlist", list);
        button(g, x + 164, y, 20, "×", false);
        if (list) {
            int row = y + 21;
            if (tracked.isEmpty()) text(g, x+6, row, "Watchlist empty", 170);
            for (var entry : tracked.entrySet()) {
                text(g, x+6, row, entry.getValue(), 154);
                text(g, x+169, row, "×", 12);
                row += 12;
            }
            if (!tracked.isEmpty()) button(g, x, y+158, WIDTH, "Clear watchlist", false);
        } else {
            text(g, x+5, y+21, chart == null ? "Open an item listing" : chart.name(), 174);
            for (int i = 0; i < 4; i++)
                button(g, x+i*46, y+36, 46, PERIODS[i], chart != null && chart.period().ordinal() == i+1);
            if (chart != null) {
                graph(g, x+6, y+56, mx, my);
                if (validId(chart.itemId())) button(g, x, y+158, WIDTH,
                        tracked.containsKey(chart.itemId()) ? "Stop tracking" : "Track price", false);
            }
        }
        String detail = status;
        if (!list && detail.isEmpty() && chart != null) {
            if (chart.currentPrice() > 0 && Double.isFinite(chart.currentPrice()))
                detail = "Cheapest lot " + amount(chart.currentPrice());
            else if (!chart.points().isEmpty())
                detail = (chart.currentPrice() == 0 ? "No listings · " : "") + "Last sale " + amount(chart.points().lastEntry().getValue());
            else if (chart.currentPrice() == 0) detail = "No listings";
        }
        text(g, x+5, y+144, detail, WIDTH-10);
    }

    private static void text(GuiGraphicsExtractor g, int x, int y, String s, int width) {
        var font = Minecraft.getInstance().font;
        g.text(font, font.plainSubstrByWidth(s, width), x, y, WidgetTheme.TEXT_SOFT);
    }

    private static void button(GuiGraphicsExtractor g, int x, int y, int width, String label, boolean selected) {
        HudSurface.fillRounded(g, x+2, y+1, width-4, 15, 4,
                selected ? WidgetTheme.PANEL_BG : WidgetTheme.PANEL_BG_SOFT);
        if (selected) g.fill(x+5, y+14, x+width-5, y+15, WidgetTheme.ACCENT_LINE);
        text(g, x + Math.max(3, (width - Minecraft.getInstance().font.width(label))/2), y+4, label, width-5);
    }

    // Collapse up to 4096 samples once, preserving the extrema in each pixel column.
    private static Plot plot;
    static final class Plot {
        final Chart source;
        final double start, span, min, max;
        final String low, high;
        final int[] top = new int[171], bottom = new int[171];

        Plot(Chart source) {
            this.source = source;
            var points = source.points();
            min = Collections.min(points.values());
            max = Collections.max(points.values());
            low = "Min " + amount(min);
            high = "Max " + amount(max);
            start = points.firstKey();
            span = Math.max(1, points.lastKey() - start);
            Arrays.fill(top, 71);
            int lastX = -1, lastY = 0;
            for (var point : points.entrySet()) {
                int px = column(point.getKey());
                int py = height(point.getValue());
                if (lastX < 0) {
                    lastX = px;
                    lastY = py;
                }
                int prev = lastY;
                for (int j = lastX; j <= px; j++) {
                    int next = px == lastX ? py : lastY + (py-lastY)*(j-lastX)/(px-lastX);
                    top[j] = Math.min(top[j], Math.min(prev, next));
                    bottom[j] = Math.max(bottom[j], Math.max(prev, next));
                    prev = next;
                }
                lastX = px;
                lastY = py;
            }
        }

        int column(long time) { return (int) Math.round(170 * ((time - start) / span)); }

        int height(double value) {
            return 68 - (max == min ? 26 : (int) Math.round(52 * ((value - min) / (max - min))));
        }

        Map.Entry<Long, Double> nearest(int column) {
            double time = start + span * Math.clamp(column, 0, 170) / 170;
            var before = source.points().floorEntry((long) Math.floor(time));
            var after = source.points().ceilingEntry((long) Math.ceil(time));
            if (before == null) return after;
            if (after == null) return before;
            return time - before.getKey() <= after.getKey() - time ? before : after;
        }
    }

    private static void graph(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        var points = chart.points();
        if (points.isEmpty()) {
            text(g, x, y+28, "No data for this period", 170);
            return;
        }
        if (plot == null || plot.source != chart) plot = new Plot(chart);
        text(g, x, y, plot.low, 83);
        text(g, x+86, y, plot.high, 86);
        HudSurface.fillRounded(g, x, y+13, 172, 58, 4, WidgetTheme.PANEL_BG_SOFT);
        for (int j = 0; j < plot.bottom.length; j++) {
            if (plot.bottom[j] > 0)
                g.fill(x+j, y+plot.top[j], x+j+1, y+plot.bottom[j]+1, WidgetTheme.TEXT_ACCENT);
        }
        if (mx >= x && mx <= x+171 && my >= y+13 && my <= y+71) {
            var near = plot.nearest(mx - x);
            int px = x + plot.column(near.getKey());
            int py = y + plot.height(near.getValue());
            g.fill(px, y+13, px+1, y+71, WidgetTheme.ACCENT_LINE);
            g.fill(px-1, py-1, px+2, py+2, WidgetTheme.TEXT_SOFT);
            String label = "Price " + amount(near.getValue());
            String full = AuctionPrices.fullAmount(near.getValue());
            if (Math.abs(near.getValue()) >= 1e6 && Minecraft.getInstance().font.width(label + "  (" + full + ")") <= 172)
                label += "  (" + full + ")";
            text(g, x, y+74, label, 172);
        }
    }
}
