package io.lands.lithium;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.behavior.LongJumpToRandomPos;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Normal
class LithiumTest {

    @Test
    void sineTableIsIdenticalToVanilla() {
        final float[] vanilla = new float[65536];
        for (int i = 0; i < vanilla.length; i++) {
            vanilla[i] = (float) Math.sin(i / 10430.378350470453);
        }
        vanilla[0] = 0.0F;
        vanilla[16384] = 1.0F;
        vanilla[32768] = 0.0F;
        vanilla[49152] = -1.0F;
        for (int i = 0; i < vanilla.length; i++) {
            assertEquals(Float.floatToRawIntBits(vanilla[i]), Float.floatToRawIntBits(CompactSineLUT.lookup(i)), "index " + i);
        }
    }

    @Test
    void longJumpsContainEachPositionOnce() {
        for (final int[] range : new int[][]{{4, 2}, {5, 5}, {3, 1}}) {
            final BlockPos center = new BlockPos(100, 64, -200);
            final Set<LongJumpToRandomPos.PossibleJump> expected = new HashSet<>();
            for (final BlockPos pos : BlockPos.betweenClosed(center.offset(-range[0], -range[1], -range[0]), center.offset(range[0], range[1], range[0]))) {
                if (!pos.equals(center)) {
                    expected.add(new LongJumpToRandomPos.PossibleJump(pos.immutable(), (int) center.distSqr(pos)));
                }
            }

            // twice, as the first one must not modify the shared list
            for (int run = 0; run < 2; run++) {
                final LongJumpChoiceList choices = LongJumpChoiceList.forCenter(center, (byte) range[0], (byte) range[1]);
                final RandomSource random = RandomSource.create(run);
                final Set<LongJumpToRandomPos.PossibleJump> actual = new HashSet<>();
                while (!choices.isEmpty()) {
                    assertTrue(actual.add(choices.removeRandomWeightedByDistanceSq(random)));
                }
                assertEquals(expected, actual);
                assertNull(choices.removeRandomWeightedByDistanceSq(random));
            }
        }
    }
}
