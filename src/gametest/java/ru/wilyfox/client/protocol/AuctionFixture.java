package ru.wilyfox.client.protocol;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import java.util.*;
import ru.wilyfox.client.hud.config.*;
import ru.wilyfox.client.hud.widget.*;
import ru.wilyfox.client.Client;

public final class AuctionFixture implements FabricClientGameTest {
    private static Object field(String key, Object... value) {
        try {
            var f = (Set.of("items","loaded","request").contains(key) ? AuctionPrices.class : AuctionMenu.class).getDeclaredField(key);
            f.setAccessible(true);
            if (value.length > 0) f.set(null,value[0]);
            return f.get(null);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static void verifyTrace(net.minecraft.client.Minecraft client) {
        var connection = client.getConnection();
        String started = AuctionDebug.toggle();
        if (!started.startsWith("Auction debug ON")) throw new AssertionError(started);
        String result;
        try {
            connection.handleOpenScreen(new ClientboundOpenScreenPacket(51, MenuType.GENERIC_9x3, Component.literal("Purchase")));
            var stack = Items.GOLD_BLOCK.getDefaultInstance();
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Buy 2B"));
            connection.handleContainerSetSlot(new ClientboundContainerSetSlotPacket(51, 7, 10, stack));
            // Synthetic outgoing click, never sent to the server.
            AuctionDebug.packet(new ServerboundContainerClickPacket(51, 7, (short)10, (byte)0, ContainerInput.PICKUP,
                    new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>(), net.minecraft.network.HashedStack.EMPTY));
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Buy 3.92B"));
            connection.handleContainerSetSlot(new ClientboundContainerSetSlotPacket(51, 8, 10, stack));
            AuctionDebug.packet(new ClientboundContainerSetSlotPacket(51, 9, 28, Items.DIAMOND.getDefaultInstance()));
            connection.handleOpenScreen(new ClientboundOpenScreenPacket(51, MenuType.GENERIC_9x3,
                    Component.literal("Покупка Итого: 500M$ Купить")));
            AuctionDebug.packet(new ServerboundContainerClickPacket(51, 9, (short)42, (byte)0, ContainerInput.PICKUP,
                    new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>(), net.minecraft.network.HashedStack.EMPTY));
            connection.handleContainerClose(new ClientboundContainerClosePacket(51));
        } finally {
            result = AuctionDebug.stop();
        }
        try {
            var trace = java.nio.file.Files.readString(java.nio.file.Path.of(result.substring("Auction debug OFF. Saved ".length())));
            if (!trace.contains("IN OPEN id=51") || !trace.contains("OUT CLICK id=51 state=7 slot=10") ||
                    !trace.contains("Buy 2B") || !trace.contains("Buy 3.92B") || trace.contains("slot=28 ") ||
                    !trace.contains("OUT CLICK id=51 state=9 slot=42") || !trace.contains("IN CLOSE id=51")) throw new AssertionError(trace);
        } catch (java.io.IOException e) { throw new AssertionError(e); }
        AuctionDebug.startProbe();
        try {
            connection.handleOpenScreen(new ClientboundOpenScreenPacket(52, MenuType.GENERIC_9x3,
                    Component.literal("Покупка Итого: 500M$ Купить")));
            if (!AuctionDebug.probing(52)) throw new AssertionError("Probe did not arm");
            client.gameMode.handleContainerInput(52, 42, 0, ContainerInput.PICKUP, client.player);
            connection.handleContainerClose(new ClientboundContainerClosePacket(52));
        } finally {
            result = AuctionDebug.stop();
        }
        try {
            var trace = java.nio.file.Files.readString(java.nio.file.Path.of(result.substring("Auction debug OFF. Saved ".length())));
            if (!trace.contains("BLOCKED id=52 slot=42") || trace.contains("OUT CLICK")) throw new AssertionError(trace);
        } catch (java.io.IOException e) { throw new AssertionError(e); }
    }

    @SuppressWarnings("unchecked")
    public void runTest(ClientGameTestContext context) {
        int scale = context.computeOnClient(c -> c.options.guiScale().get());
        int w = context.computeOnClient(c -> c.getWindow().getScreenWidth());
        int h = context.computeOnClient(c -> c.getWindow().getScreenHeight());
        boolean unclutter = context.computeOnClient(c -> ConfigManager.get().render.unclutterWidgets);
        var old = context.computeOnClient(c -> ConfigManager.get().theme.preset);
        var original = context.computeOnClient(c -> new LinkedHashSet<>(ConfigManager.get().mainLayout.widgets));
        try (var world = context.worldBuilder().create()) {
            context.runOnClient(c -> {
                c.options.guiScale().set(2);
                c.getWindow().setWindowed(1180, 664);
                c.resizeGui();
            });
            context.waitTicks(6);
            context.runOnClient(c -> {
                ConfigManager.get().render.unclutterWidgets = false;
                ConfigManager.get().theme.preset = ThemePreset.SWAMP_FROG;
                WidgetTheme.syncConfiguredTheme();
                ConfigManager.get().mainLayout.widgets.clear();
                ConfigManager.get().mainLayout.widgets.add("AuctionPricesWidget");
                ConfigManager.layoutChanged();
                verifyTrace(c);
                var inv = c.player.getInventory();
                var menu = ChestMenu.fiveRows(34,inv);
                for (int i=0; i<16; i++)
                    menu.getSlot(10+i%7+9*(i/7)).set(new ItemStack(Items.DIAMOND, new int[]{16,32,64,8,24,1,48}[i%7]));
                menu.getSlot(36).set(new ItemStack(Items.ARROW));
                menu.getSlot(44).set(new ItemStack(Items.ARROW));
                var screen = new ContainerScreen(menu,inv,Component.literal("Auction • Diamond"));
                c.gui.setScreen(screen);
                AuctionMenu.reset();
                field("owner",screen);
                field("open",true);
                var points = new TreeMap<Long,Double>();
                double[] p={1350,1380,1340,1430,1410,1540,1520,1480,1490,1390,1320,1240,1310,1290,1350,1420,1380,1440,1460,1580,1620,1550,1610,1590,1660,1700,1630,1540,1570,1490,1520,1480};
                for(int i=0;i<p.length;i++) points.put(i*18000000L,p[i]);
                field("chart",new DwAuction.Chart(null,"Diamond",DwAuction.Period.WEEK,points,Long.MAX_VALUE,"diamond", 1750));
                var items=(Map<String,String>)field("items");
                field("loaded",true);
                items.put("diamond","Diamond");
                items.put("emerald","Emerald");
                items.put("rod","Fishing Rod");
                items.put("shard","Shard");
                items.put("gold","Gold Ingot");
                items.put("pick","Diamond Pickaxe");
                var id = UUID.randomUUID();
                field("request",id);
                var buf = io.netty.buffer.Unpooled.buffer();
                try {
                    buf.writeByte(1 ^ 103);
                    DwProtocolCodec.writeLong(buf,id.getMostSignificantBits());
                    DwProtocolCodec.writeLong(buf,id.getLeastSignificantBits());
                    DwProtocolCodec.writeLong(buf,System.currentTimeMillis()+60000);
                    DwProtocolCodec.writeVarInt(buf,items.size());
                    int i=0;
                    for(var key:items.keySet()){
                        DwProtocolCodec.writeString(buf,key);
                        DwProtocolCodec.writeLong(buf,Double.doubleToRawLongBits(new double[]{1480,3250,18000,750,1125,94000}[i++]));
                    }
                    var body=new byte[buf.readableBytes()];
                    buf.readBytes(body);
                    if(!AuctionPrices.receive(body) || AuctionPrices.rows().size()!=6) throw new AssertionError("price packet");
                } finally {buf.release();}
            });
            context.waitTicks(10);
            context.takeScreenshot("auction-window");
            context.runOnClient(c -> {
                var samples = new TreeMap<Long,Double>();
                samples.put(0L, 607_140_000d);
                samples.put(92_000L, 399_999_996d);
                samples.put(100_000L, 399_999_996d);
                var inv = c.player.getInventory();
                var menu = ChestMenu.fiveRows(35, inv);
                for (int i=0; i<10; i++)
                    menu.getSlot(10+i%7+9*(i/7)).set(new ItemStack(Items.GOLD_BLOCK, i+1));
                var screen = new ContainerScreen(menu, inv, Component.literal("Auction • Gold Block"));
                c.gui.setScreen(screen);
                field("owner", screen);
                field("open", true);
                field("chart",new DwAuction.Chart(null,"Gold Block",DwAuction.Period.DAY,samples,Long.MAX_VALUE,"gold", 0));
                try {
                    var x = c.mouseHandler.getClass().getDeclaredField("xpos");
                    var y = c.mouseHandler.getClass().getDeclaredField("ypos");
                    x.setAccessible(true);
                    y.setAccessible(true);
                    x.setDouble(c.mouseHandler,(screen.width-70d)*c.getWindow().getScreenWidth()/screen.width);
                    y.setDouble(c.mouseHandler,(screen.height/2d+14)*c.getWindow().getScreenHeight()/screen.height);
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
            context.waitTicks(4);
            context.takeScreenshot("auction-quote");
            context.setScreen(() -> null);
            context.waitTicks(12);
            context.runOnClient(c -> {
                var widget=(AuctionPricesWidget)Client.getInstance().getHudRenderer().getWidgets().stream()
                        .filter(AuctionPricesWidget.class::isInstance).findFirst().orElseThrow();
                if(!widget.isVisible()) throw new AssertionError("Widget hidden after menu close");
                widget.setScale(1.5f);
                widget.setAnchorOffsets(-8,8);
                c.player.setXRot(10);
            });
            context.waitTicks(10);
            context.takeScreenshot("auction-hud-frog");
            context.runOnClient(c -> {
                ConfigManager.get().render.unclutterWidgets = true;
                ConfigManager.get().theme.preset = ThemePreset.WILD_FOX;
                WidgetTheme.syncConfiguredTheme();
            });
            context.waitTicks(6);
            context.takeScreenshot("auction-hud-fox");
            context.runOnClient(c -> {
                var connection = c.getConnection();
                for (String line : List.of("500M$ В наличии: 472 Итого: 500M$", "800M$ В наличии: 471 Итого: 800M$")) {
                    connection.handleOpenScreen(new ClientboundOpenScreenPacket(59, MenuType.GENERIC_9x3,
                            Component.literal("Покупка Золотой орех " + line + " Купить")));
                    connection.handleContainerContent(new ClientboundContainerSetContentPacket(59, 2,
                            Collections.nCopies(63, ItemStack.EMPTY), ItemStack.EMPTY));
                }
                if (!AuctionBuyGuard.INSTANCE.increased()) throw new AssertionError("Price increase missed");
            });
            context.waitTicks(6);
            context.takeScreenshot("auction-guard");
            context.runOnClient(c -> c.getConnection().handleContainerClose(new ClientboundContainerClosePacket(59)));
        } finally {
            context.runOnClient(c -> {
                ConfigManager.get().render.unclutterWidgets = unclutter;
                ConfigManager.get().theme.preset = old;
                WidgetTheme.syncConfiguredTheme();
                ConfigManager.get().mainLayout.widgets.clear();
                ConfigManager.get().mainLayout.widgets.addAll(original);
                ConfigManager.layoutChanged();
                c.options.guiScale().set(scale);
                c.getWindow().setWindowed(w,h);
                c.resizeGui();
            });
        }
    }
}
