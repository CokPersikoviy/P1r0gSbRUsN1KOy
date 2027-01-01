package ru.wilyfox.client.protocol;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import ru.wilyfox.FrogHelper;

/** Opt-in trace of server menus. Never serialize whole packets, player slots or carried stacks. */
public final class AuctionDebug {
    private static volatile BufferedWriter writer;
    private static Path file;
    private static long started;
    private static int activeId = -1;
    private static int lines;
    private static boolean probe, purchase;
    private static int lastHover = -1;
    private static long hoverStart;
    private static boolean recorded;

    private static void opened(int id, String title) {
        activeId = id;
        purchase = title.contains("Покупка") && title.contains("Итого") && title.contains("Купить");
        lastHover = -1;
    }

    public static boolean probing(int id) {
        return probe && purchase && id > 0 && id == activeId;
    }

    public static void hover(int id, int index, net.minecraft.client.gui.GuiGraphicsExtractor g) {
        if (!probing(id)) return;
        long now = System.nanoTime();
        if (index != lastHover) {
            lastHover = index;
            hoverStart = now;
            recorded = false;
        }
        if (index >= 0 && !recorded && now - hoverStart >= 500_000_000L) {
            recorded = true;
            note("HOVER id=" + id + " slot=" + index);
        }
        String text = "Auction probe - clicks blocked | Slot " + (index < 0 ? "-" : index);
        var font = Minecraft.getInstance().font;
        g.fill(2, 2, 10 + font.width(text), 16, ru.wilyfox.client.hud.widget.WidgetTheme.PANEL_BG);
        g.text(font, text, 6, 5, ru.wilyfox.client.hud.widget.WidgetTheme.TEXT_ACCENT);
    }

    public static boolean blockInput(int id, int slot) {
        if (!probing(id)) return false;
        note("BLOCKED id=" + id + " slot=" + slot);
        return true;
    }

    private static void note(String text) {
        if (writer == null) return;
        try {
            log(text);
            writer.flush();
        } catch (IOException e) {
            FrogHelper.LOGGER.warn("Could not write auction probe", e);
        }
    }

    public static String startProbe() {
        if (writer != null) return "Stop the current trace with /fhauctiondebug first.";
        String result = toggle();
        if (writer == null) return result;
        probe = true;
        note("PROBE hover only");
        return "Auction probe ON. Hover over Buy without clicking. " + file;
    }

    private AuctionDebug() {}

    public static String toggle() {
        if (writer != null) return stop();
        try {
            var dir = FabricLoader.getInstance().getGameDir().resolve("logs");
            Files.createDirectories(dir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            file = Files.createTempFile(dir, "fh-auction-" + stamp + "-", ".log");
            started = System.nanoTime();
            lines = 0;
            writer = Files.newBufferedWriter(file);
            log("START " + Instant.now() + " elapsed_ms, IN=client handler, OUT=send");
            var mc = Minecraft.getInstance();
            if (mc.player != null && mc.gui.screen() != null && mc.player.containerMenu.containerId > 0) {
                var menu = mc.player.containerMenu;
                opened(menu.containerId, mc.gui.screen().getTitle().getString());
                log("SNAPSHOT id=" + activeId + " state=" + menu.getStateId() + " title=" + mc.gui.screen().getTitle().getString());
                for (int i=0; i<menu.slots.size(); i++)
                    if (serverSlot(mc, menu, i)) slot(i, menu.getSlot(i).getItem());
            }
            writer.flush();
            return "Auction debug ON (5 min). Run /fhauctiondebug again to stop. " + file;
        } catch (IOException | RuntimeException e) {
            stop();
            FrogHelper.LOGGER.warn("Could not start auction trace", e);
            return "Could not start auction debug. Check the game log.";
        }
    }

    public static String stop() {
        if (writer == null) return "Auction debug is off.";
        try (var closing = writer) {
            log("STOP");
            closing.flush();
            return "Auction debug OFF. Saved " + file;
        } catch (IOException e) {
            FrogHelper.LOGGER.warn("Could not finish auction trace", e);
            return "Could not finish auction debug. Check the game log.";
        } finally {
            writer = null;
            probe = purchase = false;
            activeId = -1;
        }
    }

    public static void tick(Minecraft mc) {
        if (writer != null && !probing(activeId) && (lines >= 50000 || System.nanoTime() - started >= TimeUnit.MINUTES.toNanos(5)))
            mc.gui.hud.getChat().addClientSystemMessage(Component.literal(stop()));
    }

    private static boolean serverSlot(Minecraft mc, AbstractContainerMenu menu, int index) {
        return index >= 0 && index < menu.slots.size() && menu.getSlot(index).container != mc.player.getInventory();
    }

    public static void packet(Packet<?> packet) {
        if (writer == null) return;
        var mc = Minecraft.getInstance();
        if (!mc.isSameThread() || mc.player == null) return;
        try {
            var menu = mc.player.containerMenu;
            if (packet instanceof ClientboundOpenScreenPacket p) {
                opened(p.getContainerId(), p.getTitle().getString());
                log("IN OPEN id=" + activeId + " type=" + BuiltInRegistries.MENU.getKey(p.getType())
                        + " title=" + p.getTitle().getString());
            } else if (activeId <= 0) {
                return;
            } else if (packet instanceof ClientboundContainerClosePacket p && p.getContainerId() == activeId) {
                log("IN CLOSE id=" + activeId);
                activeId = -1;
            } else if (packet instanceof ServerboundContainerClosePacket p && p.getContainerId() == activeId) {
                log("OUT CLOSE id=" + activeId);
                activeId = -1;
            } else if (menu.containerId != activeId) {
                return;
            } else if (packet instanceof ClientboundContainerSetContentPacket p && p.containerId() == activeId) {
                log("IN CONTENT id=" + activeId + " state=" + p.stateId());
                for (int i=0; i<p.items().size(); i++)
                    if (serverSlot(mc, menu, i)) slot(i, p.items().get(i));
            } else if (packet instanceof ClientboundContainerSetSlotPacket p && p.getContainerId() == activeId
                    && serverSlot(mc, menu, p.getSlot())) {
                log("IN SLOT id=" + activeId + " state=" + p.getStateId());
                slot(p.getSlot(), p.getItem());
            } else if (packet instanceof ClientboundContainerSetDataPacket p && p.getContainerId() == activeId) {
                log("IN DATA id=" + activeId + " key=" + p.getId() + " value=" + p.getValue());
            } else if (packet instanceof ServerboundContainerClickPacket p && p.containerId() == activeId
                    && (purchase || serverSlot(mc, menu, p.slotNum()))) {
                log("OUT CLICK id=" + activeId + " state=" + p.stateId() + " slot=" + p.slotNum()
                        + " button=" + p.buttonNum() + " input=" + p.containerInput());
            } else if (packet instanceof ServerboundContainerButtonClickPacket p && p.containerId() == activeId) {
                log("OUT BUTTON id=" + activeId + " button=" + p.buttonId());
            } else return;
            writer.flush();
        } catch (IOException | RuntimeException e) {
            FrogHelper.LOGGER.warn("Auction trace interrupted", e);
            stop();
        }
    }

    private static void slot(int index, ItemStack stack) throws IOException {
        if (stack.isEmpty()) { log("  slot=" + index + " empty"); return; }
        var detail = new StringBuilder("  slot=").append(index).append(" item=")
                .append(BuiltInRegistries.ITEM.getKey(stack.getItem())).append(" x").append(stack.getCount());
        var name = stack.get(DataComponents.CUSTOM_NAME);
        if (name == null) name = stack.get(DataComponents.ITEM_NAME);
        if (name != null) detail.append(" name=").append(name.getString());
        var lore = stack.get(DataComponents.LORE);
        if (lore != null) for (var line : lore.lines()) detail.append(" | ").append(line.getString());
        var model = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (model != null) detail.append(" model=").append(model);
        detail.append(" itemModel=").append(stack.get(DataComponents.ITEM_MODEL));
        var custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom != null) {
            var tag = custom.copyTag();
            for (var key : tag.keySet()) {
                if (key.matches("(?i)(price|cost|amount|total|quantity|stock|unit_?price|buy_?price)"))
                    detail.append(" ").append(key).append("=").append(tag.get(key));
            }
        }
        log(detail.toString());
    }

    private static void log(String message) throws IOException {
        long elapsed = (System.nanoTime() - started) / 1_000_000;
        writer.write("+" + elapsed + "ms " + message.substring(0, Math.min(8192, message.length()))
                .replace('\n', ' ').replace('\r', ' '));
        writer.newLine();
        lines++;
    }
}
