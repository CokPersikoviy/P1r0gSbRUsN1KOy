package ru.wilyfox.client.protocol;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import ru.wilyfox.client.hud.config.WidgetCatalog;
import ru.wilyfox.utils.AtomicFileWriter;

import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.nio.file.Files;
import java.util.*;

import static ru.wilyfox.client.protocol.DwAuction.*;

/** The watch list survives menu closes. Quotes and pending requests belong to one play session. */
public final class AuctionPrices {
    public record Row(String name, String price) {}
    private static final Map<String,String> items = new LinkedHashMap<>();
    private static final Map<String,String> view = Collections.unmodifiableMap(items);
    private static List<Row> rows = List.of();
    private static UUID request;
    private static long nextFetch;
    private static boolean loaded;

    private static final DecimalFormat FORMAT = new DecimalFormat("#,##0.####", DecimalFormatSymbols.getInstance(Locale.US));

    private AuctionPrices() {}

    public static List<Row> rows() { return rows; }

    static Map<String,String> tracked() {
        if (!loaded) {
            var file = FabricLoader.getInstance().getConfigDir().resolve("froghelper-auction.json");
            loaded = true;
            if (Files.isRegularFile(file)) {
                try (var reader = Files.newBufferedReader(file)) {
                    for (var entry : JsonParser.parseReader(reader).getAsJsonObject().entrySet()) {
                        if (items.size() == LIMIT) break;
                        if (validId(entry.getKey()) && entry.getValue().isJsonPrimitive())
                            items.put(entry.getKey(), entry.getValue().getAsString());
                    }
                } catch (IOException | RuntimeException e) {
                    ru.wilyfox.FrogHelper.LOGGER.warn("Could not load tracked auction items", e);
                }
            }
        }
        return view;
    }

    static String toggle(String id, String name) {
        var updated = new LinkedHashMap<>(tracked());
        if (id == null) updated.clear();
        else if (updated.remove(id) == null) {
            if (updated.size() == LIMIT) return "Limit of 10 items";
            if (!validId(id) || name == null) return "Item data unavailable";
            updated.put(id, name);
        }
        try {
            var file = FabricLoader.getInstance().getConfigDir().resolve("froghelper-auction.json");
            AtomicFileWriter.write(file, writer -> new Gson().toJson(updated, writer));
        } catch (IOException e) {
            return "Could not save watchlist";
        }
        items.clear();
        items.putAll(updated);
        reset();
        return items.isEmpty() || WidgetCatalog.AUCTION_PRICES.isAdded() ? "" : "Add Auction Prices to your HUD";
    }

    static void reset() {
        request = null;
        rows = List.of();
        nextFetch = 0;
    }

    static void tick(long now) {
        if (now < nextFetch || !WidgetCatalog.AUCTION_PRICES.isAdded() || tracked().isEmpty()) return;
        if (rows.isEmpty() || request != null) publish(Map.of());
        request = UUID.randomUUID();
        nextFetch = now + 30_000L;
        try {
            ClientPlayNetworking.send(new DwEvoPlusPayload(fetch(request, items.keySet())));
        } catch (RuntimeException e) {
            request = null;
            publish(Map.of());
            ru.wilyfox.FrogHelper.LOGGER.debug("Auction prices unavailable", e);
        }
    }

    static boolean receive(byte[] body) {
        try {
            Prices result = prices(body);
            if (request != null && request.equals(result.request())) {
                request = null;
                long now = System.currentTimeMillis();
                nextFetch = Math.max(now + 15_000L, result.expiresAt());
                publish(result.prices());
            }
            return true;
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            return false;
        }
    }

    private static void publish(Map<String,Double> values) {
        rows = items.entrySet().stream().map(entry -> {
            Double price = values.get(entry.getKey());
            return new Row(entry.getValue().replaceAll("§.", ""), price == null ? "—" : amount(price));
        }).toList();
    }

    static String amount(double value) {
        if (Math.abs(value) >= 1e9) return Math.round(value/1e7)/100.0 + "B";
        if (Math.abs(value) >= 1e6) return Math.round(value/1e4)/100.0 + "M";
        return FORMAT.format(value).replace(',', ' ');
    }
}
