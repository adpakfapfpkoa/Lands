/**
 * Updates whole lines of powered and activator rails at once, instead of each rail searching for power again after
 * each change of another one.
 * <p>
 * The algorithm is from <a href="https://github.com/EasterGhost/RailOptimization">RailOptimization</a> (GPL-3.0, which
 * began as a fork of <a href="https://github.com/FxMorin/RailOptimization">FxMorin's RailOptimization</a>).
 * Differences to the mod:
 * <ul>
 *     <li>all state belongs to a region, and there are no thread locals or counters shared between regions</li>
 *     <li>vanilla logic is used close to the edge of a region or to unloaded chunks</li>
 *     <li>BlockRedstoneEvent and BlockPhysicsEvent are called, vanilla logic is used if plugins cancel changes</li>
 *     <li>blocks are changed using Level#setBlock instead of writing to chunk sections directly</li>
 *     <li>confirmed rails are only remembered for the current tick</li>
 *     <li>there's no configurable power limit</li>
 * </ul>
 */
@org.jspecify.annotations.NullMarked
package io.lands.rail;
