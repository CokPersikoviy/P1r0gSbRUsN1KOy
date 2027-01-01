package ru.wilyfox.client.hud.widget;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import ru.wilyfox.bridge.BossHealthOverlayAccessor;
import ru.wilyfox.client.hud.HudEditingScreen;
import ru.wilyfox.client.hud.config.WidgetCatalog;
import ru.wilyfox.client.hud.internal.HudFrameClock;
import ru.wilyfox.client.hud.layer.HudLayer;
import ru.wilyfox.client.protocol.DiamondWorldProtocolClient;

import static ru.wilyfox.client.hud.widget.WidgetMetrics.*;

public final class ActivityWidget extends AbstractWidget {
    private final WidgetCatalog catalog;
    private final List<String> lines = new ArrayList<>();
    private long frame = -1;
    private int width, height;

    public ActivityWidget(int x, int y, HudLayer layer, WidgetCatalog catalog) {
        super(x, y, layer);
        this.catalog = catalog;
        setConfigKey(catalog.key());
    }

    private void prepare() {
        if (frame == HudFrameClock.current()) return;
        frame = HudFrameClock.current();
        var mc = Minecraft.getInstance();
        lines.clear();
        if (catalog == WidgetCatalog.ACTIVE_QUEST) {
            if (mc.gui.hud.getBossOverlay() instanceof BossHealthOverlayAccessor overlay) {
                for (var event : overlay.froghelper$getEvents()) {
                    for (String line : QuestPanel.read(event.getName()).lines()) {
                        while (mc.font.width(line) > 210) {
                            String prefix = mc.font.plainSubstrByWidth(line, 210);
                            if (prefix.isEmpty()) break;
                            int cut = prefix.lastIndexOf(' ');
                            if (cut <= 0) cut = prefix.length();
                            lines.add(line.substring(0, cut));
                            line = line.substring(cut).stripLeading();
                        }
                        lines.add(line);
                    }
                }
            }
        } else {
            long now = System.currentTimeMillis();
            for (var reward : DiamondWorldProtocolClient.worldData().rewards()) {
                long seconds = (reward.expiresAt() - now + 999) / 1000;
                if (seconds > 0) lines.add(mc.font.plainSubstrByWidth(reward.dungeon(), 128) + " ×" + reward.items()
                        + "  " + seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60);
            }
        }
        if (lines.isEmpty() && mc.gui.screen() instanceof HudEditingScreen) {
            if (catalog == WidgetCatalog.ACTIVE_QUEST) lines.addAll(List.of("Treasure hunt", "Collect crystals  7/10"));
            else lines.add("Fortress ×3  04:32");
        }
        boolean title = WidgetUtils.showWidgetTitles();
        width = title ? mc.font.width(getDisplayName()) : 0;
        for (String line : lines) width = Math.max(width, mc.font.width(line));
        width += PAD_X * 2;
        height = PAD_Y * 2 + (lines.size() + (title ? 1 : 0)) * (mc.font.lineHeight + ROW_GAP) - ROW_GAP;
    }

    @Override public String getDisplayName() { return catalog.title(); }
    @Override public boolean isVisible() {
        if (!isInLayout()) return false;
        prepare();
        return !lines.isEmpty();
    }
    @Override public int getWidth() { prepare(); return Math.round(width * scale); }
    @Override public int getHeight() { prepare(); return Math.round(height * scale); }

    @Override public void render(GuiGraphicsExtractor g, DeltaTracker tick) {
        if (!isVisible()) return;
        var font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        try {
            g.pose().translate(startX, startY);
            g.pose().scale(scale, scale);
            HudSurface.drawPanel(g, width, height);
            int y = PAD_Y;
            if (WidgetUtils.showWidgetTitles()) {
                g.text(font, getDisplayName(), PAD_X, y, WidgetTheme.TITLE);
                y += font.lineHeight + ROW_GAP;
            }
            for (String line : lines) {
                g.text(font, line, PAD_X, y, WidgetTheme.TEXT_PRIMARY);
                y += font.lineHeight + ROW_GAP;
            }
        } finally {
            g.pose().popMatrix();
        }
    }
}
