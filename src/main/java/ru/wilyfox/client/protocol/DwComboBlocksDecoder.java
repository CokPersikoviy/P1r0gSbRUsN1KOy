package ru.wilyfox.client.protocol;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;

public final class DwComboBlocksDecoder {
    private DwComboBlocksDecoder() {
    }

    public static DwComboBlocksPacket decode(byte[] data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));

        try {
            int blocks = DwProtocolCodec.readInt(buf);
            long total = buf.readableBytes() >= Long.BYTES ? DwProtocolCodec.readLong(buf) : -1L;
            return new DwComboBlocksPacket(blocks, total);
        } finally {
            buf.release();
        }
    }
}
