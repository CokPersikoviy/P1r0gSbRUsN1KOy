package ru.wilyfox.client.clan;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import ru.wilyfox.client.hud.menu.FhDialogScreen;
import ru.wilyfox.client.hud.widget.WidgetTheme;

import java.math.BigInteger;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

final class ClanDebtScreen extends FhDialogScreen {
    private final Supplier<Map<String, Long>> balances;
    private final DebtHistoryScreen.Loader history;
    private final NumberFormat money = NumberFormat.getIntegerInstance(Locale.forLanguageTag("ru-RU"));
    private List<Map.Entry<String, Long>> rows = List.of();
    private Map<String, Long> previous;
    private String total, exactTotal;
    private int left, top, panelWidth, panelHeight, capacity, offset;

    ClanDebtScreen(String clan, Supplier<Map<String, Long>> balances) {
        this(clan, balances, ClanDebts::history);
    }

    ClanDebtScreen(String clan, Supplier<Map<String, Long>> balances, DebtHistoryScreen.Loader history) {
        super(Component.literal("Treasury debts  ·  " + clan));
        this.balances = balances;
        this.history = history;
    }

    @Override protected void init() {
        super.init();
        panelWidth = Math.min(380, width - 20);
        panelHeight = Math.min(Math.min(340, height - 20), 100 + 18 * Math.max(5, balances.get().size()));
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        capacity = Math.max(1, (panelHeight - 100) / 18);
        button(left + panelWidth - 94, top + panelHeight - 30, 82,
                Component.literal("Done"), true, this::onClose);
    }

    @Override protected void extractDialogContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
        var current = balances.get();
        if (previous != current) {
            previous = current;
            rows = current.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue()
                    .reversed().thenComparing(Map.Entry::getKey, String.CASE_INSENSITIVE_ORDER)).toList();
            BigInteger sum = rows.stream().map(e -> BigInteger.valueOf(e.getValue()))
                    .reduce(BigInteger.ZERO, BigInteger::add);
            total = DebtMoney.format(sum);
            exactTotal = money.format(sum);
        }
        offset = Math.clamp(offset, 0, Math.max(0, rows.size() - capacity));
        dialog(g, left, top, panelWidth, panelHeight, 0xC5101823);
        int x = left + 14, right = left + panelWidth - 14;
        g.text(font, "Total owed", x, top + 31, WidgetTheme.TEXT_PRIMARY);
        g.text(font, total, right - font.width(total), top + 31, 0xFFFFCF78);
        if (mx >= right - font.width(total) && mx <= right && my >= top + 29 && my < top + 43)
            g.setTooltipForNextFrame(font, Component.literal(exactTotal), mx, my);
        g.text(font, "Player", x, top + 51, 0xFFC1CDDC);
        g.text(font, "Debt", right - font.width("Debt"), top + 51, 0xFFC1CDDC);
        if (rows.isEmpty()) g.centeredText(font, "No outstanding debts", width / 2, top + 73, WidgetTheme.TEXT_PRIMARY);
        int end = Math.min(rows.size(), offset + capacity);
        for (int i = offset; i < end; i++) {
            int y = top + 66 + (i - offset) * 18;
            boolean hover = rowAt(mx, my) == i;
            if (hover || (i & 1) == 0) g.fill(x - 5, y, right + 5, y + 18, hover ? 0x403DDABA : WidgetTheme.PANEL_BG_SOFT);
            var row = rows.get(i);
            String amount = DebtMoney.format(row.getValue());
            if (hover && mx >= right - font.width(amount) - 4)
                g.setTooltipForNextFrame(font, Component.literal(money.format(row.getValue())), mx, my);
            g.text(font, row.getKey(), x, y + 5, hover ? 0xFF82EED3 : WidgetTheme.TEXT_PRIMARY);
            g.text(font, amount, right - font.width(amount), y + 5, WidgetTheme.TITLE);
        }
        if (!rows.isEmpty()) g.text(font, rows.size() > capacity ? (offset + 1) + "–" + end + " of " + rows.size() + "  ·  Click for history" : "Click a player to view history",
                x, top + panelHeight - 24, 0xFFC1CDDC);
    }

    private int rowAt(double x, double y) {
        if (x < left + 9 || x >= left + panelWidth - 9 || y < top + 66 || y >= top + 66 + capacity * 18) return -1;
        return offset + (int)(y - top - 66) / 18;
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int i = rowAt(event.x(), event.y());
        if (event.button() == 0 && i >= 0 && i < rows.size()) {
            var row = rows.get(i);
            minecraft.gui.setScreen(new DebtHistoryScreen(this, row.getKey(), row.getValue(), history));
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        offset -= (int) Math.signum(dy);
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
}
