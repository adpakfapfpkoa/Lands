package io.lands.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Random;
import net.minecraft.network.CompressionDecoder;
import net.minecraft.network.CompressionEncoder;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/**
 * Compression with Java, used where the native library isn't available
 */
@Normal
class CompressionFallbackTest {

    @Test
    void packetsSurviveCompression() {
        final EmbeddedChannel encoder = new EmbeddedChannel(new CompressionEncoder(null, 256));
        final EmbeddedChannel decoder = new EmbeddedChannel(new CompressionDecoder(null, 256, true));
        final Random random = new Random(1);
        for (final int length : new int[]{256, 100_000, 300, 10}) {
            final byte[] content = new byte[length];
            random.nextBytes(content);
            for (final ByteBuf input : new ByteBuf[]{
                Unpooled.wrappedBuffer(content),
                Unpooled.directBuffer(length + 3).writeZero(3).writeBytes(content).skipBytes(3),
                Unpooled.wrappedBuffer(Unpooled.wrappedBuffer(content, 0, 5), Unpooled.wrappedBuffer(content, 5, length - 5))
            }) {
                encoder.writeOutbound(input);
                decoder.writeInbound((Object) encoder.readOutbound());
                final ByteBuf output = decoder.readInbound();
                final byte[] result = new byte[output.readableBytes()];
                output.readBytes(result);
                output.release();
                assertArrayEquals(content, result);
            }
        }
        encoder.finishAndReleaseAll();
        decoder.finishAndReleaseAll();
    }
}
