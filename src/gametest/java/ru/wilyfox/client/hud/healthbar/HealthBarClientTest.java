package ru.wilyfox.client.hud.healthbar;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.level.block.Blocks;
import ru.wilyfox.client.hud.config.ConfigManager;
import ru.wilyfox.client.hud.config.PlayerHealthBarsConfig;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class HealthBarClientTest implements FabricClientGameTest {
    @Override public void runTest(ClientGameTestContext context) {
        var original = ConfigManager.get().playerHealthBars;
        try (var world = context.worldBuilder().create()) {
            context.waitTicks(15);
            context.runOnClient(mc -> {
                ConfigManager.get().playerHealthBars = new PlayerHealthBarsConfig();
                mc.player.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), 0, 0);
            });
            context.waitTicks(4);
            context.runOnClient(mc -> {
                check();
                var player = mc.player;
                var other = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), "TestPlayer"));
                other.setId(2100001);
                other.snapTo(player.getX(), player.getY(), player.getZ() + 4);
                mc.level.addEntity(other);
                verifyProjection(other);
                other.snapTo(player.getX(), player.getY(), player.getZ() + 4);
                PlayerHealthBarRenderer.clearVisibilityCache();
                for (int x = -1; x <= 1; x++)
                    mc.level.setBlock(player.blockPosition().offset(x, 2, 2), Blocks.STONE.defaultBlockState(), 3);
            });
            context.waitTicks(16);
            context.takeScreenshot("hp-covered");
            context.runOnClient(mc -> {
                check("bar", "NORMAL");
                for (int x = -1; x <= 1; x++)
                    mc.level.setBlock(mc.player.blockPosition().offset(x, 2, 2), Blocks.AIR.defaultBlockState(), 3);
            });
            context.waitTicks(12);
            context.takeScreenshot("hp-open");
            context.runOnClient(mc -> {
                check("bar", "NORMAL");
                ConfigManager.get().playerHealthBars.showNumericHp = false;
                check("bar");
                ConfigManager.get().playerHealthBars.showNumericHp = true;
                for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++)
                    mc.level.setBlock(mc.player.blockPosition().offset(x, y, 2), Blocks.STONE.defaultBlockState(), 3);
                PlayerHealthBarRenderer.clearVisibilityCache();
                check("bar", "SEE_THROUGH");
            });
            context.waitTicks(12);
            context.takeScreenshot("hp-occluded");
            context.runOnClient(mc -> {
                var camera = mc.getEntityRenderDispatcher().camera;
                var previous = camera.entity();
                try {
                    camera.setEntity(mc.level.getEntity(2100001));
                    check();
                } finally {
                    camera.setEntity(previous);
                }
            });
        } finally {
            ConfigManager.get().playerHealthBars = original;
        }
    }

    private static void verifyProjection(RemotePlayer other) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        var camera = mc.getEntityRenderDispatcher().camera;
        var eye = camera.position();
        double y = mc.player.getY();
        for (int distance : new int[]{20, 10, 4, 2}) {
            other.snapTo(eye.x, y, eye.z + distance);
            float width = measure(1, "bar", "NORMAL");
            // 1008 px viewport, 70 degree vertical FOV. Includes the glyph's trailing advance.
            if (Math.abs(width - 240f / distance) > 1f) throw new AssertionError("Unexpected projected HP width " + width);
        }
        other.snapTo(eye.x - 15, y, eye.z + 2);
        other.moveOrInterpolateTo(eye.add(15, y - eye.y, 2));
        for (int tick = 0; tick < 3; tick++) {
            other.setOldPosAndRot();
            other.getInterpolation().interpolate();
            if (tick == 1) {
                if (Math.abs((other.xOld + other.getX()) / 2 - eye.x) > .01)
                    throw new AssertionError("Fixture missed the camera crossing");
                measure(.5f);
            }
        }
        other.snapTo(eye.x, y, eye.z - 10);
        check();
        other.snapTo(eye.x, y, eye.z + 2);
        other.moveOrInterpolateTo(eye.add(.5, y - eye.y, 2));
        other.getInterpolation().interpolate();
        measure(.5f, "bar", "NORMAL");
        other.getInterpolation().cancel();
    }

    private static void check(String... expected) {
        measure(1, expected);
    }

    private static float measure(float partialTick, String... expected) {
        var calls = new ArrayList<String>();
        float[] width = {0};
        var collector = (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),
                new Class<?>[]{SubmitNodeCollector.class}, (proxy, method, args) -> {
                    if (method.getName().equals("submitCustomGeometry")) calls.add("bar");
                    if (method.getName().equals("submitText")) {
                        calls.add(args[5].toString());
                        var mc = net.minecraft.client.Minecraft.getInstance();
                        var view = mc.getEntityRenderDispatcher().camera.getViewRotationMatrix(new org.joml.Matrix4f());
                        var matrix = view.mul(((PoseStack)args[0]).last().pose());
                        float advance = mc.font.width((net.minecraft.util.FormattedCharSequence) args[3]);
                        width[0] = (float)(advance * matrix.m00() * 504 / (-matrix.m32() * Math.tan(Math.toRadians(35))));
                    }
                    return method.getName().equals("order") ? proxy : null;
                });
        PlayerHealthBarRenderer.render(new PoseStack(), collector, partialTick);
        if (!calls.equals(List.of(expected))) throw new AssertionError("Unexpected health submissions " + calls);
        return width[0];
    }
}
