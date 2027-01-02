package io.lands.randomtick;

/**
 * Systematic sampling of sections, weighted by their number of tickable blocks.
 * <p>
 * Vanilla picks {@code speed} of the 4096 blocks of each section, so a section expects {@code tickable * speed / 4096}
 * ticks. This keeps a running total over all sections instead, and gives a tick each time it passes 4096. With a random
 * start, each section expects the same number of ticks as in vanilla.
 */
final class WeightedSampler {

    private static final int BLOCKS = 4096;

    private long total;

    /**
     * @param start random, from 0 to 4095
     */
    WeightedSampler(final int start) {
        this.total = start;
    }

    /**
     * Adds a section, and returns how many ticks it gets
     */
    long take(final int tickable, final int speed) {
        this.total += (long) tickable * speed;
        final long ticks = this.total / BLOCKS;
        this.total %= BLOCKS;
        return ticks;
    }
}
