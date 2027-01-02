package io.lands.randomtick;

import ca.spottedleaf.moonrise.common.PlatformHooks;
import ca.spottedleaf.moonrise.common.list.ShortList;
import ca.spottedleaf.moonrise.common.util.WorldUtil;
import ca.spottedleaf.moonrise.patches.block_counting.BlockCountingChunkSection;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;

/**
 * Rewritten random ticking, which draws a random number only for the blocks it ticks, rather than for each section.
 * <p>
 * The idea of weighted sampling is from the random tick system of Leaf.
 */
public final class RandomTicking {

    private RandomTicking() {
    }

    /**
     * Random ticks the blocks of the chunks of one region, on its thread
     */
    public static void tick(final ServerLevel level, final LevelChunk[] chunks, final int count, final int speed,
                            final RandomSource random) {
        final WeightedSampler sampler = new WeightedSampler(random.nextInt(4096));
        final int minSection = WorldUtil.getMinSection(level);
        final boolean doubleTickFluids = !PlatformHooks.get().configFixMC224294();

        for (int i = 0; i < count; ++i) {
            final LevelChunk chunk = chunks[i];
            final LevelChunkSection[] sections = chunk.getSections();
            for (int sectionIndex = 0; sectionIndex < sections.length; ++sectionIndex) {
                final LevelChunkSection section = sections[sectionIndex];
                if (!section.isRandomlyTickingBlocks()) {
                    continue;
                }

                final ShortList tickable = ((BlockCountingChunkSection) section).moonrise$getTickingBlockList();
                for (long ticks = sampler.take(tickable.size(), speed); ticks > 0; --ticks) {
                    // an earlier tick may have changed the section
                    final int size = tickable.size();
                    if (size == 0) {
                        break;
                    }
                    final int location = tickable.getRaw(random.nextInt(size)) & 0xFFFF;
                    final ChunkPos chunkPos = chunk.getPos();
                    final BlockState state = section.getStates().get(location);
                    final BlockPos pos = new BlockPos(
                        (chunkPos.x() << 4) | (location & 15),
                        ((sectionIndex + minSection) << 4) | ((location >>> 8) & 15),
                        (chunkPos.z() << 4) | ((location >>> 4) & 15)
                    );

                    state.randomTick(level, pos, random);
                    if (doubleTickFluids) {
                        final FluidState fluidState = state.getFluidState();
                        if (fluidState.isRandomlyTicking()) {
                            fluidState.randomTick(level, pos, random);
                        }
                    }
                }
            }
        }
    }
}
