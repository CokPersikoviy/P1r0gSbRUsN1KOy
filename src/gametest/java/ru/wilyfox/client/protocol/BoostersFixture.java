package ru.wilyfox.client.protocol;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import ru.wilyfox.client.Client;
import ru.wilyfox.client.booster.BoosterStore.Kind;
import ru.wilyfox.client.hud.HudEditingScreen;
import ru.wilyfox.client.hud.config.*;
import ru.wilyfox.client.hud.widget.BoostersWidget;
import ru.wilyfox.client.hud.widget.WidgetTheme;

public final class BoostersFixture implements FabricClientGameTest {
    private static void populate() {
        var buffer = Unpooled.buffer();
        try {
            var field = DiamondWorldProtocolClient.class.getDeclaredField("STATE");
            field.setAccessible(true);
            var state = (ProtocolState) field.get(null);
            double[] multipliers = {1.5, 2, 1.3, 1.8, 1.5, 2.5};
            int[] seconds = {1441, 2682, 936, 3240, 756, 1830};
            DwProtocolCodec.writeVarInt(buffer, multipliers.length);
            for (int id = 0; id < multipliers.length; id++) {
                DwProtocolCodec.writeVarInt(buffer, id);
                DwProtocolCodec.writeVarInt(buffer, 1);
                DwProtocolCodec.writeLong(buffer, seconds[id] * 1000L);
                DwProtocolCodec.writeLong(buffer, Double.doubleToRawLongBits(multipliers[id]));
            }
            byte[] data = new byte[buffer.readableBytes()];
            buffer.readBytes(data);
            if (!ProtocolPayloadHandlers.handleBoosters(state, data)) throw new AssertionError("Invalid fixture");
            for (var kind : Kind.values())
                if (!state.boosterStore.getSnapshot(kind).hasAny()) throw new AssertionError(kind);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        } finally {
            buffer.release();
        }
    }

    @Override public void runTest(ClientGameTestContext context) {
        var original = context.computeOnClient(c -> ConfigManager.snapshot());
        int scale = context.computeOnClient(c -> c.options.guiScale().get());
        int width = context.computeOnClient(c -> c.getWindow().getScreenWidth());
        int height = context.computeOnClient(c -> c.getWindow().getScreenHeight());
        var renderer = Client.getInstance().getHudRenderer();
        try (var world = context.worldBuilder().create()) {
            context.runOnClient(c -> {
                c.options.guiScale().set(2);
                c.getWindow().setWindowed(1440, 820);
                c.resizeGui();
                var config = ConfigManager.get();
                config.theme.preset = ThemePreset.SWAMP_FROG;
                WidgetTheme.syncConfiguredTheme();
                config.render.unclutterWidgets = false;
                config.boosters = new BoostersConfig();
                config.mainLayout.widgets.clear();
                config.mainLayout.widgets.add(WidgetCatalog.BOOSTERS.key());
                config.widgetLayouts.clear();
                ConfigManager.layoutChanged();
                populate();
            });
            context.waitTicks(16);
            var widget = context.computeOnClient(c -> (BoostersWidget) renderer.getWidgets().stream()
                    .filter(BoostersWidget.class::isInstance).findFirst().orElseThrow());
            context.runOnClient(c -> {
                c.player.setXRot(10);
                widget.setScale(1.5f);
                widget.setAnchorOffsets(-10, 10);
                if (!widget.isVisible()) throw new AssertionError("Compact mode hidden");
            });
            context.waitTicks(8);
            context.takeScreenshot("boosters-compact");
            context.runOnClient(c -> {
                ConfigManager.get().boosters.compact = false;
                widget.setScale(1f);
                if (widget.getWidth() + 24 > c.getWindow().getGuiScaledWidth())
                    throw new AssertionError("Detailed width " + widget.getWidth());
            });
            context.waitTicks(8);
            context.takeScreenshot("boosters-detailed");
            context.runOnClient(c -> {
                ConfigManager.get().boosters.compact = true;
                c.gui.setScreen(new HudEditingScreen(renderer));
                renderer.setEditing(true);
            });
            context.waitTicks(5);
            context.runOnClient(c -> {
                if (!renderer.openWidgetSettings(widget)) throw new AssertionError("Settings unavailable");
            });
            context.waitTicks(6);
            context.runOnClient(c -> renderer.onMouseScrolled(c.gui.screen().width/2, c.gui.screen().height/2, -10, false, false));
            context.waitTicks(6);
            context.takeScreenshot("boosters-filters");
            context.setScreen(() -> null);
        } finally {
            context.runOnClient(c -> {
                renderer.setSettings(false);
                renderer.setEditing(false);
                ConfigManager.restoreSnapshot(original);
                WidgetTheme.syncConfiguredTheme();
                c.options.guiScale().set(scale);
                c.getWindow().setWindowed(width, height);
                c.resizeGui();
            });
        }
    }
}
