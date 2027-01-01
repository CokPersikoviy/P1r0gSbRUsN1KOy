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
    private static UUID request, previous;
    private static int timeouts;
    private static long sentAt;
    private static final long MIN_INTERVAL = 2_000L;
    private static long nextFetch;
    private static boolean loaded;

    private static final DecimalFormat FORMAT = new DecimalFormat("#,##0.####", DecimalFormatSymbols.getInstance(Locale.US));

    private static final DecimalFormat SHORT = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
    private static final String[] UNITS = {"M", "B", "T", "Q", "Qi", "Sx"};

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
        request = previous = null;
        timeouts = 0;
        rows = List.of();
        nextFetch = 0;
    }

    static void tick(long now) {
        if (now < nextFetch || !WidgetCatalog.AUCTION_PRICES.isAdded() || tracked().isEmpty()) return;
        if (rows.isEmpty()) publish(Map.of(), java.util.Set.of());
        // Accept a late reply from the last attempt until a newer quote arrives.
        if (request != null) {
            previous = request;
            markStale();
            timeouts = Math.min(3, timeouts + 1);
            ru.wilyfox.FrogHelper.LOGGER.debug("Auction quote timeout after {} ms", now - sentAt);
        }
        request = UUID.randomUUID();
        sentAt = now;
        nextFetch = now + retryDelay(timeouts);
        try {
            ClientPlayNetworking.send(new DwEvoPlusPayload(fetch(request, items.keySet())));
        } catch (RuntimeException e) {
            request = null;
            markStale();
            timeouts = Math.min(3, timeouts + 1);
            ru.wilyfox.FrogHelper.LOGGER.debug("Auction prices unavailable", e);
        }
    }

    static boolean receive(byte[] body) {
        try {
            Prices result = prices(body);
            if (result.request() != null && result.request().equals(request)) {
                long now = System.currentTimeMillis();
                request = previous = null;
                timeouts = 0;
                nextFetch = refreshAt(now, result.expiresAt());
                ru.wilyfox.FrogHelper.LOGGER.debug("Auction quotes received in {} ms, refresh in {} ms",
                        now - sentAt, nextFetch - now);
                publish(result.prices(), result.noListings());
            } else if (result.request() != null && result.request().equals(previous)) {
                previous = null;
                publish(result.prices(), result.noListings());
            }
            return true;
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            return false;
        }
    }

    private static void markStale() {
        rows = rows.stream().map(row -> row.price().equals("No data") || row.price().startsWith("~")
                ? row : new Row(row.name(), "~" + row.price())).toList();
    }

    private static void publish(Map<String,Double> values, java.util.Set<String> noListings) {
        rows = items.entrySet().stream().map(entry -> {
            Double price = values.get(entry.getKey());
            return new Row(entry.getValue().replaceAll("§.", ""), price == null ? "No data"
                    : noListings.contains(entry.getKey()) ? "No listings · " + amount(price) : amount(price));
        }).toList();
    }

    static long refreshAt(long now, long expiresAt) {
        // DiamondWorld sends an absolute cache deadline. Guard against expired/zero TTL.
        return Math.max(now + MIN_INTERVAL, expiresAt);
    }

    static long retryDelay(int failures) {
        return Math.min(30_000L, 6_000L << Math.clamp(failures, 0, 3));
    }

    static String fullAmount(double value) {
        return FORMAT.format(value).replace(',', ' ');
    }

    static String amount(double value) {
        if (Math.abs(value) < 1e6) return fullAmount(value);
        int unit = 0;
        double scaled = value / 1e6;
        while (Math.abs(scaled) >= 999.995 && unit < UNITS.length - 1) {
            scaled /= 1000;
            unit++;
        }
        return SHORT.format(scaled) + UNITS[unit];
    }
}
