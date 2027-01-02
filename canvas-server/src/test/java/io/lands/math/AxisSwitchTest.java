package io.lands.math;

import net.minecraft.core.AxisCycle;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Normal
public class AxisSwitchTest {

    @Test
    public void cyclesLikeVanilla() {
        final Direction.Axis[] axes = Direction.Axis.values();
        for (final Direction.Axis axis : axes) {
            assertEquals(axes[Math.floorMod(axis.ordinal() + 1, 3)], AxisCycle.FORWARD.cycle(axis));
            assertEquals(axes[Math.floorMod(axis.ordinal() - 1, 3)], AxisCycle.BACKWARD.cycle(axis));
        }
    }

    @Test
    public void boundsLikeVanilla() {
        final AABB box = new AABB(1, 2, 3, 4, 5, 6);
        for (final Direction.Axis axis : Direction.Axis.values()) {
            assertEquals(axis.choose(box.minX, box.minY, box.minZ), box.min(axis));
            assertEquals(axis.choose(box.maxX, box.maxY, box.maxZ), box.max(axis));
        }
    }
}
