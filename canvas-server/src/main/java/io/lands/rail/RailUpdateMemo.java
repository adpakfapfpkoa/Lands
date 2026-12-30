package io.lands.rail;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;

/**
 * Remembers which rails are known to have the correct state, until any block in the region is changed or the tick ends.
 * Rails receive many updates which don't change anything after a line of them was updated.
 */
final class RailUpdateMemo {
    private static final int MAX_SIZE = 256;
    private final Long2BooleanOpenHashMap confirmed = new Long2BooleanOpenHashMap();
    private long version = -1L;
    private long tick = -1L;

    boolean isConfirmed(long position, boolean powered, long currentVersion, long currentTick) {
        return this.version == currentVersion && this.tick == currentTick
            && this.confirmed.containsKey(position) && this.confirmed.get(position) == powered;
    }

    void confirm(long position, boolean powered, long currentVersion, long currentTick) {
        if (this.version != currentVersion || this.tick != currentTick || this.confirmed.size() >= MAX_SIZE) {
            this.confirmed.clear();
            this.version = currentVersion;
            this.tick = currentTick;
        }
        this.confirmed.put(position, powered);
    }
}
