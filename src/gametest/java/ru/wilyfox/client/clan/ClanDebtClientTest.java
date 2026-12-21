package ru.wilyfox.client.clan;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class ClanDebtClientTest implements FabricClientGameTest {
    private static DebtHistoryScreen.Entry entry(int id, String time, String kind, String actor, long delta, long balance) {
        long at = LocalDateTime.parse("2026-12-" + time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return new DebtHistoryScreen.Entry(id, at, kind, actor, delta * 100_000_000L, balance * 100_000_000L);
    }

    @Override public void runTest(ClientGameTestContext context) {
        int scale = context.computeOnClient(c -> c.options.guiScale().get());
        int width = context.computeOnClient(c -> c.getWindow().getScreenWidth());
        int height = context.computeOnClient(c -> c.getWindow().getScreenHeight());
        try (var world = context.worldBuilder().create()) {
            context.runOnClient(c -> {
                c.options.guiScale().set(2);
                c.getWindow().setWindowed(1100, 720);
                c.resizeGui();
            });
            context.waitTicks(8);
            var balances = Map.of("Kirito_kek", 125_000_000_000_000L, "fekza", 81_250_000_000_000L,
                    "SnowFox", 5_300_000_000_000L, "Alex", 275_000_000_000L, "LimeTea", 95_000_000L, "Raven", 40_000L);
            var history = List.of(
                    entry(7,"21T18:42","deposit","Kirito_kek",-250000,1250000),
                    entry(6,"21T16:07","repay","Fox",-50000,1500000),
                    entry(5,"20T22:15","add","Alex",100000,1550000),
                    entry(4,"20T19:31","deposit","Kirito_kek",-300000,1450000),
                    entry(3,"19T21:03","loan","Alex",750000,1750000),
                    entry(2,"19T15:22","deposit","Kirito_kek",-500000,1000000),
                    entry(1,"18T13:05","loan","Fox",1500000,1500000));
            context.setScreen(() -> new ClanDebtScreen("Wolves", () -> balances, (nick, before) -> {
                if (!nick.equals("Kirito_kek") || before != 0) throw new AssertionError("Wrong debtor");
                return CompletableFuture.completedFuture(history);
            }));
            context.waitTicks(6);
            context.takeScreenshot("clan-debts");
            context.runOnClient(c -> {
                var screen = (ClanDebtScreen)c.gui.screen();
                screen.mouseClicked(new MouseButtonEvent(screen.width / 2 - 120, screen.height / 2 - 30,
                        new MouseButtonInfo(0, 0)), false);
            });
            context.waitTicks(6);
            context.runOnClient(c -> {
                if (!(c.gui.screen() instanceof DebtHistoryScreen)) throw new AssertionError("History did not open");
            });
            context.takeScreenshot("clan-debt-history");
            context.runOnClient(c -> {
                c.gui.screen().onClose();
                if (!(c.gui.screen() instanceof ClanDebtScreen)) throw new AssertionError("Back failed");
            });
        } finally {
            context.runOnClient(c -> {
                c.gui.setScreen(null);
                c.options.guiScale().set(scale);
                c.getWindow().setWindowed(width, height);
                c.resizeGui();
            });
        }
    }
}
