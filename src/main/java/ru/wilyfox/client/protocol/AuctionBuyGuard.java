package ru.wilyfox.client.protocol;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.world.inventory.MenuType;
import ru.wilyfox.client.hud.widget.HudSurface;
import static ru.wilyfox.client.hud.widget.WidgetTheme.*;

/** Client-thread guard for the resource-pack purchase menu. No clicks are queued or replayed. */
public final class AuctionBuyGuard {
    public static final AuctionBuyGuard INSTANCE = new AuctionBuyGuard();
    private static final Pattern SPACING = Pattern.compile("\\p{Co}+");
    private static final Pattern QUOTE = Pattern.compile(
            "Покупка (.+?) ([0-9]+(?:[.,][0-9]+)?)([a-zA-Z]{0,2}) *[$] В наличии: *([0-9 ]+) Итого:.*");
    private static final int WIDTH = 190;
    private int id = -1;
    private Quote quote, displayed;
    private BigDecimal accepted;
    private boolean ready, pending;
    private int stockBefore;
    private long sentAt;

    record Quote(String item, BigDecimal unit, String label, int stock) {}

    static Quote parse(String title) {
        String clean = SPACING.matcher(title.replaceAll("§.", "")).replaceAll(" ")
                .replace('\u00a0', ' ').trim().replaceAll(" +", " ");
        var m = QUOTE.matcher(clean);
        if (!m.matches()) return null;
        int power = switch (m.group(3).toUpperCase(Locale.ROOT)) {
            case "" -> 0;
            case "K" -> 3;
            case "M" -> 6;
            case "B" -> 9;
            case "T" -> 12;
            case "Q", "QA", "QD" -> 15;
            case "QI" -> 18;
            case "SX" -> 21;
            default -> -1;
        };
        if (power < 0 || m.group(2).length() > 30) return null;
        try {
            var price = new BigDecimal(m.group(2).replace(',', '.')).movePointRight(power);
            int stock = Integer.parseInt(m.group(4).replace(" ", ""));
            return price.signum() > 0 && stock > 0
                    ? new Quote(m.group(1), price, m.group(2) + m.group(3), stock) : null;
        } catch (NumberFormatException invalid) {
            return null;
        }
    }

    public void reset() {
        id = -1;
        quote = displayed = null;
        accepted = null;
        ready = pending = false;
    }

    public void open(ClientboundOpenScreenPacket packet) {
        String title = packet.getTitle().getString();
        if (packet.getType() != MenuType.GENERIC_9x3 || !title.contains("Покупка")
                || !title.contains("Итого") || !title.contains("Купить")) {
            reset();
            return;
        }
        update(packet.getContainerId(), title);
    }

    // DiamondWorld replaces the Screen twice for one update, retaining the container ID.
    void update(int container, String title) {
        if (container != id) reset();
        id = container;
        ready = false;
        Quote next = parse(title);
        if (next != null && quote != null && !next.item.equals(quote.item)) {
            pending = false;
            accepted = null;
        }
        if (next == null || !next.equals(quote)) displayed = null;
        quote = next;
    }

    public void content(int container) {
        if (container != id || quote == null) return;
        ready = true;
        if (accepted == null || quote.unit.compareTo(accepted) < 0) accepted = quote.unit;
        if (pending && quote.stock < stockBefore) pending = false;
    }

    boolean increased() {
        return ready && accepted != null && quote.unit.compareTo(accepted) > 0;
    }

    public boolean block(int container, int slot) {
        if (id < 0 || container != id || AuctionDebug.probing(id)) return false;
        if (increased()) return true;
        // The observed buy click is 43. Cover both lower inventory rows of
        // the button, leaving the quantity controls and navigation available.
        if (slot < 36 || slot >= 54) return false;
        if (!ready || pending) return true;
        pending = true;
        stockBefore = quote.stock;
        sentAt = System.nanoTime();
        return false;
    }

    boolean accept(Quote shown) {
        if (shown == null || !shown.equals(quote) || !increased() || pending) return false;
        accepted = quote.unit;
        displayed = null;
        return true;
    }

    public boolean click(Screen screen, int container, double mx, double my, int button) {
        if (container != id || !increased() || AuctionDebug.probing(id)) return false;
        double x = mx - (screen.width-WIDTH)/2, y = my - (screen.height/2-76);
        if (button == 0 && y >= 48 && y < 66) {
            if (x >= 8 && x < 82) screen.onClose();
            else if (x >= 88 && x < WIDTH-8) accept(displayed);
        }
        return true;
    }

    public void render(Screen screen, int container, GuiGraphicsExtractor g) {
        if (id < 0 || id != container || AuctionDebug.probing(id)) return;
        var font = Minecraft.getInstance().font;
        int x = (screen.width-WIDTH)/2, y = screen.height/2-76;
        if (!increased()) {
            if (ready && !pending) return;
            String text = !ready ? "Waiting for a valid price" :
                    System.nanoTime()-sentAt < 3_000_000_000L ? "Waiting for stock update" : "No stock update - reopen menu";
            int w = font.width(text);
            HudSurface.fillRounded(g, (screen.width-w)/2-5, y, w+10, 17, 4, withAlpha(PANEL_BG, 245));
            g.text(font, text, (screen.width-w)/2, y+5, TEXT_ACCENT);
            return;
        }
        displayed = quote;
        HudSurface.fillRounded(g, x, y, WIDTH, 72, 5, withAlpha(PANEL_BG, 250));
        g.fill(x+6, y, x+WIDTH-6, y+1, STATUS_WARNING);
        String percent = quote.unit.subtract(accepted).movePointRight(2)
                .divide(accepted, 2, RoundingMode.CEILING).stripTrailingZeros().toPlainString();
        g.text(font, font.plainSubstrByWidth("Price increased  +" + percent + "%", WIDTH-16), x+8, y+7, STATUS_WARNING);
        g.text(font, font.plainSubstrByWidth(quote.item, WIDTH-16), x+8, y+20, TEXT_SOFT);
        g.text(font, "Unit: " + AuctionPrices.amount(accepted.doubleValue()) + " -> " + quote.label,
                x+8, y+33, TEXT_PRIMARY);
        HudSurface.fillRounded(g, x+8, y+48, 74, 18, 3, BAR_BG);
        g.text(font, "Cancel", x+25, y+53, TEXT_SOFT);
        HudSurface.fillRounded(g, x+88, y+48, WIDTH-96, 18, 3, BAR_BG);
        g.text(font, pending ? "Await stock" : "Accept price", x+98, y+53, pending ? TEXT_MUTED : TEXT_ACCENT);
    }
}
