package io.lands.lithium;

/**
 * A replacement for the sine lookup table of {@link net.minecraft.util.Mth}, which only stores a quarter of the values
 * (64 KB instead of 256 KB). The others are calculated using these identities:
 * <ul>
 *     <li>sin(-x) = -sin(x)</li>
 *     <li>sin(x) = sin(pi - x)</li>
 * </ul>
 * The results are the same as those of vanilla.
 *
 * @author coderbot16   Author of the original (and very clever) implementation in Rust:
 *  https://gitlab.com/coderbot16/i73/-/tree/master/i73-trig/src
 * @author jellysquid3  Additional optimizations, port to Java
 */
public final class CompactSineLUT {

    private static final double SCALE = 10430.378350470453;
    private static final int[] SINE_TABLE_INT = new int[16384 + 1];

    static {
        for (int i = 0; i < SINE_TABLE_INT.length; i++) {
            SINE_TABLE_INT[i] = Float.floatToRawIntBits((float) Math.sin(i / SCALE));
        }
        SINE_TABLE_INT[0] = Float.floatToRawIntBits(0.0F);
        SINE_TABLE_INT[16384] = Float.floatToRawIntBits(1.0F);
    }

    private CompactSineLUT() {
    }

    // [VanillaCopy] Mth#sin(double)
    public static float sin(final double d) {
        return d >= 0.0
            ? lookup((int) (long) (d * SCALE + 0.5) & 0xFFFF)
            : -lookup((int) (long) (-d * SCALE + 0.5) & 0xFFFF);
    }

    // [VanillaCopy] Mth#cos(double)
    public static float cos(final double d) {
        return d >= 0.0
            ? lookup((int) (long) (d * SCALE + 16384.0 + 0.5) & 0xFFFF)
            : lookup((int) (long) (-d * SCALE + 16384.0 + 0.5) & 0xFFFF);
    }

    static float lookup(final int index) {
        // sin(pi) is positive zero in vanilla, the code below would return negative zero
        if (index == 32768) {
            return 0.0F;
        }

        // sin(-x) = -sin(x), so negate the value if x > pi
        final int neg = (index & 0x8000) << 16;

        // All bits set if (pi/2 <= x), none set otherwise
        final int mask = (index << 17) >> 31;

        // sin(x) = sin(pi - x)
        int pos = (0x8001 & mask) + (index ^ mask);
        pos &= 0x7fff;

        // Invert the sign bit as needed
        return Float.intBitsToFloat(SINE_TABLE_INT[pos] ^ neg);
    }
}
