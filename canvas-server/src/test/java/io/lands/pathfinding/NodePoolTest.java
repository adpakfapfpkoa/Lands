package io.lands.pathfinding;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@Normal
class NodePoolTest {

    // also catches fields added to Node by an update
    @Test
    void resetNodeMatchesNewNode() throws IllegalAccessException {
        final Node used = new Node(1, 2, 3);
        used.heapIdx = 5;
        used.g = used.h = used.f = used.walkedDistance = used.costMalus = 4.0F;
        used.cameFrom = new Node(0, 0, 0);
        used.closed = true;
        used.type = PathType.WATER;
        used.landsReset(-7, 8, -9);

        final Node fresh = new Node(-7, 8, -9);
        for (final Field field : Node.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                field.setAccessible(true);
                assertEquals(field.get(fresh), field.get(used), field.getName());
            }
        }
    }

    @Test
    void onlyOneSearchHoldsThePool() {
        final NodePool pool = NodePool.acquire();
        assertNotNull(pool);
        assertNull(NodePool.acquire());
        pool.release();
        assertSame(pool, NodePool.acquire());
        pool.release();
    }

    @Test
    void nodesAreReusedAfterReleaseAndUpToCapacity() {
        final NodePool pool = NodePool.acquire();
        final Node first = pool.get(0, 0, 0);
        assertNotSame(first, pool.get(0, 0, 0));
        for (int i = 2; i < NodePool.CAPACITY; i++) {
            pool.get(i, 0, 0);
        }
        final Node overflow = pool.get(1, 1, 1);
        pool.release();

        final NodePool again = NodePool.acquire();
        assertSame(first, again.get(2, 2, 2));
        for (int i = 1; i < NodePool.CAPACITY; i++) {
            again.get(i, 0, 0);
        }
        assertNotSame(overflow, again.get(1, 1, 1));
        again.release();
    }
}
