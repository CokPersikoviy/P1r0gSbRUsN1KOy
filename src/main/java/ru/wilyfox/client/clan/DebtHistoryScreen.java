package ru.wilyfox.client.clan;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import ru.wilyfox.client.hud.menu.FhDialogScreen;
import ru.wilyfox.client.hud.widget.WidgetTheme;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

final class DebtHistoryScreen extends FhDialogScreen {
    record Entry(long id, long at, String kind, String actor, long delta, long balance) {
        String action() {
            return switch (kind) {
                case "loan" -> "Выдал";
                case "deposit" -> "Погасил";
                case "add" -> "Начислил вручную";
                case "repay" -> "Списал вручную";
                default -> "Изменил долг";
            };
        }
    }

    interface Loader {
        CompletableFuture<List<Entry>> load(String nick, long before);
    }

    private final ClanDebtScreen parent;
    private final String nick;
    private final Loader loader;
    private final List<Entry> entries = new ArrayList<>();
    private final NumberFormat money = NumberFormat.getIntegerInstance(Locale.forLanguageTag("ru-RU"));
    private final DateTimeFormatter date = DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm").withZone(ZoneId.systemDefault());
    private long balance;
    private int left, top, w, h, capacity, offset;
    private boolean loading, failed, more = true;

    DebtHistoryScreen(ClanDebtScreen parent, String nick, long balance, Loader loader) {
        super(Component.literal("История долга  ·  " + nick));
        this.parent = parent;
        this.nick = nick;
        this.balance = balance;
        this.loader = loader;
    }

    @Override protected void init() {
        super.init();
        w = Math.min(380, width - 20);
        capacity = Math.clamp((height - 110) / 32, 1, 7);
        h = 90 + 32 * capacity;
        left = (width - w) / 2;
        top = (height - h) / 2;
        button(left + w - 98, top + h - 30, 86, Component.literal("К списку"), true, this::onClose);
        if (entries.isEmpty()) load();
    }

    private void load() {
        if (loading || !more) return;
        loading = true;
        failed = false;
        long cursor = entries.isEmpty() ? 0 : entries.getLast().id();
        loader.load(nick, cursor).whenCompleteAsync((page, error) -> {
            loading = false;
            failed = error != null;
            if (failed) return;
            entries.addAll(page);
            more = page.size() == 50;
            if (!entries.isEmpty()) balance = entries.getFirst().balance();
        }, minecraft);
    }

    @Override protected void extractDialogContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
        dialog(g, left, top, w, h, 0xC5101823);
        int x = left + 14, right = left + w - 14;
        g.text(font, "Осталось вернуть", x, top + 32, WidgetTheme.TEXT_PRIMARY);
        String sum = DebtMoney.format(balance);
        if (mx >= right - font.width(sum) && mx <= right && my >= top + 30 && my < top + 44)
            g.setTooltipForNextFrame(font, Component.literal(money.format(balance)), mx, my);
        g.text(font, sum, right - font.width(sum), top + 32, 0xFFFFCF78);
        g.fill(x, top + 47, right, top + 48, WidgetTheme.GRID_LINE);
        offset = Math.clamp(offset, 0, Math.max(0, entries.size() - capacity));
        int end = Math.min(entries.size(), offset + capacity);
        for (int i = offset; i < end; i++) {
            var e = entries.get(i);
            int y = top + 53 + (i - offset) * 32;
            int color = e.delta() > 0 ? 0xFFFFBA78 : 0xFF74E3BF;
            if ((i & 1) == 0) g.fill(x - 5, y, right + 5, y + 30, WidgetTheme.PANEL_BG_SOFT);
            g.fill(x - 5, y + 4, x - 3, y + 26, color);
            String change = (e.delta() > 0 ? "+" : "−") + DebtMoney.format(Math.abs(e.delta()));
            String label = e.action() + "  ·  " + e.actor();
            int available = right - x - font.width(change) - 12;
            if (font.width(label) > available) {
                if (my >= y && my < y + 30) g.setTooltipForNextFrame(font, Component.literal(label), mx, my);
                label = font.plainSubstrByWidth(label, available - font.width("…")) + "…";
            }
            g.text(font, label, x + 3, y + 5, WidgetTheme.TITLE);
            g.text(font, change, right - font.width(change), y + 5, color);
            g.text(font, date.format(Instant.ofEpochMilli(e.at())), x + 3, y + 17, 0xFFC1CDDC);
            String rest = "Остаток  " + DebtMoney.format(e.balance());
            if (mx >= right - font.width(rest) && mx <= right && my >= y && my < y + 30) {
                String exact = my < y + 15 ? (e.delta() > 0 ? "+" : "") + money.format(e.delta()) : money.format(e.balance());
                g.setTooltipForNextFrame(font, Component.literal(exact), mx, my);
            }
            g.text(font, rest, right - font.width(rest), y + 17, 0xFFC1CDDC);
        }
        String status = failed ? "Ошибка загрузки. Прокрутите вниз" : loading ? "Загрузка…"
                : entries.isEmpty() ? "История пока пуста"
                : (offset + 1) + "–" + end + " из " + entries.size() + (more ? "+" : "") + "  ·  Местное время";
        g.text(font, status, x, top + h - 24, 0xFFC1CDDC);
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        offset = Math.clamp(offset - (int)Math.signum(dy), 0, Math.max(0, entries.size() - capacity));
        if (dy < 0 && offset + capacity >= entries.size() - 3) load();
        return true;
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
