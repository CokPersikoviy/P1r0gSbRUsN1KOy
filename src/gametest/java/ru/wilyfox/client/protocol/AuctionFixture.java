package ru.wilyfox.client.protocol;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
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
                field("chart",new DwAuction.Chart(null,"Diamond",DwAuction.Period.WEEK,points,Long.MAX_VALUE,"diamond"));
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
