package ru.wilyfox.client.protocol;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import ru.wilyfox.client.booster.BoosterStore;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class DwBoostersDecoder {
    // Wire order is independent of the order used by the client.
    private static final BoosterStore.Kind[] TYPES = {
            BoosterStore.Kind.SHARD, BoosterStore.Kind.MONEY, BoosterStore.Kind.SHAFT,
            BoosterStore.Kind.CRAFT, BoosterStore.Kind.NIBBLE, BoosterStore.Kind.TREASURE
    };

    private DwBoostersDecoder() {
    }

    public static DwBoostersPacket decode(byte[] data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));

        try {
            int groupCount = DwProtocolCodec.readCollectionSize(buf);
            Map<BoosterStore.Kind, List<BoosterStore.ProtocolEntry>> boosters = new EnumMap<>(BoosterStore.Kind.class);

            for (int i = 0; i < groupCount; i++) {
                int type = DwProtocolCodec.readVarInt(buf);
                int entryCount = DwProtocolCodec.readCollectionSize(buf);
                if (entryCount > buf.readableBytes() / 16) {
                    throw new IllegalArgumentException("Truncated booster group");
                }
                if (type < 0 || type >= TYPES.length) {
                    buf.skipBytes(entryCount * 16);
                    continue;
                }
                List<BoosterStore.ProtocolEntry> entries = new ArrayList<>(entryCount);

                for (int j = 0; j < entryCount; j++) {
                    long remainingMillis = DwProtocolCodec.readLong(buf);
                    double multiplier = DwProtocolCodec.readDouble(buf);
                    entries.add(new BoosterStore.ProtocolEntry(multiplier, remainingMillis));
                }

                boosters.put(TYPES[type], entries);
            }

            return new DwBoostersPacket(boosters);
        } finally {
            buf.release();
        }
    }
}
