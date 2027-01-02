package io.lands.pathfinding;

import net.minecraft.world.level.pathfinder.Node;

/**
 * Path nodes reused between the searches of one tick thread. A search takes the pool, and no node
 * handed out by it may be referenced after {@link #release()}: a finished path is copied first.
 */
public final class NodePool {
    // enough for any search by a vanilla mob; nodes above this are allocated normally
    static final int CAPACITY = 4096;
    private static final ThreadLocal<NodePool> POOL = ThreadLocal.withInitial(NodePool::new);

    private final Node[] nodes = new Node[CAPACITY];
    private int used;
    private boolean taken;

    /** Returns the pool of this thread, or null if a search on this thread already holds it. */
    public static NodePool acquire() {
        final NodePool pool = POOL.get();
        if (pool.taken) {
            return null;
        }
        pool.taken = true;
        return pool;
    }

    public Node get(final int x, final int y, final int z) {
        if (this.used == CAPACITY) {
            return new Node(x, y, z);
        }
        Node node = this.nodes[this.used];
        if (node == null) {
            this.nodes[this.used] = node = new Node(x, y, z);
        } else {
            node.landsReset(x, y, z);
        }
        this.used++;
        return node;
    }

    public void release() {
        this.used = 0;
        this.taken = false;
    }
}
