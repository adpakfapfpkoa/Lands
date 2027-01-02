package io.lands.pathfinding;

import io.papermc.paper.threadedregions.RegionizedWorldData;
import io.papermc.paper.threadedregions.TickRegionScheduler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.entity.Mob;

/**
 * The mobs of a region which may have to recompute their path when the shape of a block changes. Vanilla asks every mob
 * about every change, but a mob which isn't riding and has no path always says no, so only the others are kept here.
 * <p>
 * The list is rebuilt on the next use after anything which could add a mob to it: a mob gaining a path or a vehicle,
 * mobs joining or leaving the region, and regions merging. Mobs which lose their path stay listed until then, which does
 * no harm, as they are still asked. The order is the one of the mobs of the region, as in vanilla.
 */
public final class PathingMobs {

    private final List<Mob> mobs = new ArrayList<>();
    private boolean outdated = true;

    public List<Mob> of(final Iterator<Mob> navigating) {
        if (this.outdated) {
            while (navigating.hasNext()) {
                final Mob mob = navigating.next();
                // a rider may use the navigation of its vehicle, so it is always asked
                if (mob.isPassenger() || mob.getNavigation().getPath() != null) {
                    this.mobs.add(mob);
                }
            }
            this.outdated = false;
        }
        return this.mobs;
    }

    public void invalidate() {
        this.mobs.clear();
        this.outdated = true;
    }

    /** For changes made to a mob while its region ticks it. */
    public static void invalidateCurrentRegion() {
        final RegionizedWorldData data = TickRegionScheduler.getCurrentRegionizedWorldData();
        if (data != null) {
            data.pathingMobs.invalidate();
        }
    }
}
