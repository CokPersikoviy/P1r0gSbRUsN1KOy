package ru.wilyfox.client.hud.fishing;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import ru.wilyfox.client.hud.config.ConfigManager;
import ru.wilyfox.client.hud.config.FishingConfig;
import ru.wilyfox.client.protocol.DiamondWorldProtocolClient;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import ru.wilyfox.client.hud.widget.WidgetTheme;
import ru.wilyfox.client.hud.widget.WidgetUtils;
import ru.wilyfox.utils.WorldToScreen;

public final class FishingSpotOverlayRenderer {
    private static final long LIFETIME_MS = 1000L;
    private static final double HORIZONTAL_FOOTPRINT_SCALE = 3.5D;

    private FishingSpotOverlayRenderer() {
    }

    private static java.util.List<Vec3> positions() {
        return DiamondWorldProtocolClient.worldData().spots(DiamondWorldProtocolClient.getCurrentGameLocation());
    }

    private static int markerColor() {
        var config = ConfigManager.get().fishing;
        return config.markerTheme ? WidgetTheme.ACCENT_LINE : config.markerColor | 0xFF000000;
    }

    // A server point can be several blocks above or below the surface.
    private static Vec3 surface(net.minecraft.client.multiplayer.ClientLevel level, Vec3 point) {
        var pos = net.minecraft.core.BlockPos.containing(point).mutable();
        boolean above = level.getFluidState(pos).isEmpty();
        for (int step = 0; step < 6; step++) {
            if (above) pos.move(0, -1, 0);
            var fluid = level.getFluidState(pos);
            if (!fluid.isEmpty() && (above || level.getFluidState(pos.above()).isEmpty()))
                return new Vec3(point.x, pos.getY() + fluid.getHeight(level, pos), point.z);
            if (!above) pos.move(0, 1, 0);
        }
        return point;
    }

    public static void register() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            var config = ConfigManager.get().fishing;
            if (!config.showFishingMarkers) return;
            var points = positions();
            var level = Minecraft.getInstance().level;
            if (level == null || points.isEmpty()) return;
            int color = markerColor();
            float width = Math.clamp(config.markerWidth, 1, 5);
            try (var collection = context.levelRenderer().collectPerFrameRenderThreadGizmos()) {
                for (Vec3 raw : points) {
                    if (!level.hasChunkAt(net.minecraft.core.BlockPos.containing(raw))) continue;
                    Vec3 point = surface(level, raw);
                    var box = AABB.ofSize(point, 2, 0.5, 2);
                    if (!context.levelState().cameraRenderState.cullFrustum.isVisible(box)) continue;
                    if (config.markerShape == FishingConfig.MarkerShape.BOX) {
                        Gizmos.cuboid(box, GizmoStyle.stroke(color, width)).setAlwaysOnTop();
                    } else {
                        Vec3 prev = point.add(1, 0.02, 0);
                        for (int i = 1; i <= 48; i++) {
                            double angle = Math.TAU * i / 48;
                            Vec3 next = point.add(Math.cos(angle), 0.02, Math.sin(angle));
                            Gizmos.line(prev, next, color, width).setAlwaysOnTop();
                            prev = next;
                        }
                    }
                }
            }
        });
    }

    public static void render(GuiGraphicsExtractor context) {
        if (!positions().isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.gameRenderer == null) {
            return;
        }

        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 cameraPos = camera.position();
        long now = System.currentTimeMillis();

        for (FishingSpot spot : FishingSpotTracker.getInstance().getActiveSpots()) {
            Vec3 renderPos = spot.center();

            WorldToScreen.ScreenPoint point = WorldToScreen.project(renderPos);
            if (point == null) {
                continue;
            }

            double distance = cameraPos.distanceTo(renderPos);

            int size = getPulsingMarkerSize(spot, distance);
            int alpha = getMarkerAlpha(spot.bubbleCount(), now - spot.latestTimestamp());

            if (alpha <= 8) {
                continue;
            }

            int half = size / 2;
            int color = WidgetTheme.withAlpha(markerColor(), alpha);

            WidgetUtils.drawCorners(
                    context,
                    point.x() - half,
                    point.y() - half,
                    size,
                    size,
                    color
            );
        }
    }

    private static int getMarkerSize(double distance) {
        // Ближе = больше, дальше = меньше
        // ~0-3 блока -> крупнее
        // ~20+ блоков -> компактнее
        float t = (float) Math.max(0.0, Math.min(1.0, (distance - 2.0) / 18.0));
        return Math.round((float) ((7.0f - t * 4.0f) * HORIZONTAL_FOOTPRINT_SCALE));
    }

    private static int getMarkerAlpha(int bubbleCount, long ageMs) {
        // Even a single recognized server packet must produce a visible marker.
        float bubbleFactor = Math.max(0.35f, Math.min(1.0f, bubbleCount / 45.0f));

        // Мягкий fade-out по возрасту:
        // чем ближе к удалению, тем слабее
        float ageFactor = 1.0f - Math.max(0.0f, Math.min(1.0f, ageMs / (float) LIFETIME_MS));

        // Немного смягчаем затухание, чтобы не исчезал слишком рано
        ageFactor = 0.35f + ageFactor * 0.65f;

        return Math.round(255.0f * bubbleFactor * ageFactor);
    }

    private static int getPulsingMarkerSize(FishingSpot spot, double distance) {
        float t = (float) Math.max(0.0, Math.min(1.0, (distance - 2.0) / 18.0));
        float baseSize = (float) ((7.0f - t * 4.0f) * HORIZONTAL_FOOTPRINT_SCALE);

        double time = System.currentTimeMillis() / 1000.0;
        double phase = (spot.center().x + spot.center().z) * 0.8;
        double pulse = Math.sin(time * 2.2 + phase);

        float amplitude = 2f - t * 0.5f;
        return Math.round(baseSize + (float) pulse * amplitude);
    }
}
