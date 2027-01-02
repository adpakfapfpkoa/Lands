package io.lands.pathfinding;

import java.util.List;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Normal
class PathingMobsTest {

    private static Mob mob(final boolean hasPath, final boolean rides) {
        final PathNavigation navigation = mock(PathNavigation.class);
        when(navigation.getPath()).thenReturn(hasPath ? mock(Path.class) : null);
        final Mob mob = mock(Mob.class);
        when(mob.getNavigation()).thenReturn(navigation);
        when(mob.isPassenger()).thenReturn(rides);
        return mob;
    }

    @Test
    void keepsMobsWithPathsAndRidersInOrder() {
        final Mob walking = mob(true, false);
        final Mob rider = mob(false, true);
        final Mob other = mob(true, false);

        final PathingMobs pathing = new PathingMobs();
        assertEquals(List.of(walking, rider, other), pathing.of(List.of(walking, mob(false, false), rider, other).iterator()));
    }

    @Test
    void rebuildsOnlyAfterInvalidation() {
        final Mob first = mob(true, false);
        final Mob second = mob(true, false);
        final PathingMobs pathing = new PathingMobs();
        pathing.of(List.of(first).iterator());

        assertEquals(List.of(first), pathing.of(List.of(first, second).iterator()));
        pathing.invalidate();
        assertEquals(List.of(first, second), pathing.of(List.of(first, second).iterator()));
    }
}
