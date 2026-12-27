package ru.wilyfox.client.hud.widget;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.wilyfox.client.hud.HudEditingScreen;
import ru.wilyfox.client.hud.config.WidgetCatalog;
import ru.wilyfox.client.hud.layer.HudLayer;
import ru.wilyfox.client.protocol.AuctionMenu;
import ru.wilyfox.client.protocol.AuctionPrices;
import ru.wilyfox.client.protocol.AuctionPrices.Row;
import java.util.List;

import static ru.wilyfox.client.hud.widget.WidgetMetrics.*;

public final class AuctionPricesWidget extends AbstractWidget {
    private static final List<Row> PREVIEW = List.of(new Row("Diamond", "1 480"), new Row("Emerald", "3 250"));
    private static final String TITLE = "Auction";
    private static final String UNIT = "Unit price";
    private static final int GAP = 16;
    private List<Row> source;
    private List<Row> lines = List.of();
    private boolean titled;
    private Font font;
    private int contentWidth, contentHeight;

    public AuctionPricesWidget(int x, int y, HudLayer layer) { super(x, y, layer); }

    private List<Row> data() {
        var rows = AuctionPrices.rows();
        return rows.isEmpty() && Minecraft.getInstance().gui.screen() instanceof HudEditingScreen ? PREVIEW : rows;
    }

    private void measure() {
        var rows = data();
        boolean showTitle = WidgetUtils.showWidgetTitles();
        var currentFont = Minecraft.getInstance().font;
        if (source == rows && titled == showTitle && font == currentFont) return;
        source = rows;
        font = currentFont;
        titled = showTitle;
        lines = rows.stream().map(row -> new Row(
                font.width(row.name()) > 140 ? font.plainSubstrByWidth(row.name(), 132) + "…" : row.name(),
                row.price())).toList();
        int names = titled ? font.width(TITLE) : 0;
        int prices = titled ? font.width(UNIT) : 0;
        for (Row row : lines) {
            names = Math.max(names, font.width(row.name()));
            prices = Math.max(prices, font.width(row.price()));
        }
        contentWidth = PAD_X*2 + names + GAP + prices;
        contentHeight = PAD_Y*2 + (titled ? font.lineHeight + ROW_GAP : 0)
                + Math.max(1, lines.size()) * (font.lineHeight + ROW_GAP) - ROW_GAP;
    }

    @Override public String getDisplayName() { return WidgetCatalog.AUCTION_PRICES.title(); }
    @Override public boolean isVisible() { return isInLayout() && !AuctionMenu.panelOpen() && !data().isEmpty(); }
    @Override public int getWidth() { measure(); return Math.round(contentWidth * scale); }
    @Override public int getHeight() { measure(); return Math.round(contentHeight * scale); }

    @Override public void render(GuiGraphicsExtractor g, DeltaTracker tick) {
        if (!isVisible()) return;
        measure();
        g.pose().pushMatrix();
        try {
            g.pose().translate(startX, startY);
            g.pose().scale(scale, scale);
            HudSurface.drawPanel(g, contentWidth, contentHeight);
            int y = PAD_Y;
            int right = contentWidth - PAD_X;
            if (titled) {
                g.text(font, TITLE, PAD_X, y, WidgetTheme.TITLE);
                g.text(font, UNIT, right - font.width(UNIT), y, WidgetTheme.TEXT_PRIMARY);
                y += font.lineHeight + ROW_GAP;
            }
            for (Row row : lines) {
                g.text(font, row.name(), PAD_X, y, WidgetTheme.TEXT_SOFT);
                g.text(font, row.price(), right - font.width(row.price()), y, WidgetTheme.TEXT_ACCENT);
                y += font.lineHeight + ROW_GAP;
            }
        } finally {
            g.pose().popMatrix();
        }
    }
}
