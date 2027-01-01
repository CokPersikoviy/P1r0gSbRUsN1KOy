package ru.wilyfox.client.protocol;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import static ru.wilyfox.client.protocol.DwProtocolCodec.*;

final class DwAuction {
    static final int LIMIT = 10;
    static final int MAX_ID = 256;
    enum Period { NONE, DAY, WEEK, MONTH, SEASON }
    record Chart(UUID request, String name, Period period, NavigableMap<Long, Double> points,
                 long expiresAt, String itemId, double currentPrice) {
        Chart(UUID request, String name, Period period, NavigableMap<Long, Double> points, long expiresAt, String itemId) {
            this(request, name, period, points, expiresAt, itemId, -1);
        }
    }
    record Prices(UUID request, long expiresAt, Map<String, Double> prices, Set<String> noListings) {}

    static byte[] history(UUID id, Period period) {
        if (period == Period.NONE) throw new IllegalArgumentException("Invalid period");
        // DiamondWorld selects the item from the open auction menu.
        return request("auction_price_chart_request", id, b -> writeVarInt(b, period.ordinal()));
    }

    static boolean validId(String id) {
        return id != null && !id.isBlank() && id.getBytes(StandardCharsets.UTF_8).length <= MAX_ID;
    }

    static byte[] fetch(UUID id, Collection<String> items) {
        if (items.isEmpty() || items.size() > LIMIT || !items.stream().allMatch(DwAuction::validId))
            throw new IllegalArgumentException("Invalid auction item list");
        return request("auction_fetch_req", id, b -> {
            writeVarInt(b, items.size());
            items.forEach(item -> writeString(b, item));
        });
    }

    private static byte[] request(String type, UUID id, Consumer<ByteBuf> body) {
        ByteBuf b = Unpooled.buffer();
        try {
            writeString(b, type);
            writeLong(b, id.getMostSignificantBits());
            writeLong(b, id.getLeastSignificantBits());
            body.accept(b);
            byte[] data = new byte[b.readableBytes()];
            b.readBytes(data);
            return data;
        } finally {
            b.release();
        }
    }

    private static UUID requestId(ByteBuf b) {
        return readBoolean(b) ? new UUID(readLong(b), readLong(b)) : null;
    }

    static Chart chart(byte[] body) {
        ByteBuf b = Unpooled.wrappedBuffer(body);
        try {
            UUID id = requestId(b);
            String name = readString(b, 512);
            int period = readVarInt(b);
            int size = readCollectionSize(b);
            if (period < 0 || period >= Period.values().length || size > 4096 || size > b.readableBytes() / 16)
                throw new IllegalArgumentException("Invalid auction chart");
            var points = new TreeMap<Long, Double>();
            for (int i = 0; i < size; i++) {
                long time = readLong(b);
                double price = readDouble(b);
                if (Double.isFinite(price)) points.put(time, price);
            }
            long expires = readLong(b);
            String item = b.isReadable() ? readString(b, MAX_ID) : "";
            return new Chart(id, name, Period.values()[period], points, expires, item, b.readableBytes() >= 8 ? readDouble(b) : -1);
        } finally {
            b.release();
        }
    }

    static Prices prices(byte[] body) {
        ByteBuf b = Unpooled.wrappedBuffer(body);
        try {
            UUID id = requestId(b);
            long expires = readLong(b);
            int count = readCollectionSize(b);
            if (count > LIMIT) throw new IllegalArgumentException("Too many auction prices");
            var prices = new HashMap<String, Double>();
            for (int i = 0; i < count; i++) {
                String item = readString(b, MAX_ID);
                double price = readDouble(b);
                if (Double.isFinite(price) && price >= 0) prices.put(item, price);
            }
            int missing = b.isReadable() ? readCollectionSize(b) : 0;
            if (missing > LIMIT) throw new IllegalArgumentException("Too many unavailable items");
            Set<String> noListings = new HashSet<>();
            for (int i = 0; i < missing; i++) noListings.add(readString(b, MAX_ID));
            return new Prices(id, expires, prices, noListings);
        } finally {
            b.release();
        }
    }
}
