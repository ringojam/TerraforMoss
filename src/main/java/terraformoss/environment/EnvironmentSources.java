package terraformoss.environment;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import terraformoss.core.environment.EnvironmentCalculator;
import terraformoss.core.environment.EnvironmentCalculator.SourceEffect;
import terraformoss.registry.ModTags;

/**
 * Identifies the environment source at one position (block tags + fluid tags + block state). Exactly one effect
 * per position — the first match in strength order — so a position matching several tags never counts twice.
 *
 * <p>Fluids: any fluid state in {@code #minecraft:lava} / {@code #minecraft:water} counts — sources, flowing
 * fluid and waterlogged blocks alike (one position = one effect).
 */
public final class EnvironmentSources {
    private EnvironmentSources() {
    }

    public static SourceEffect effectAt(BlockGetter level, BlockPos pos) {
        FluidState fluid = level.getFluidState(pos);
        if (fluid.is(FluidTags.LAVA)) {
            return EnvironmentCalculator.LAVA;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(ModTags.Blocks.HEAT_SOURCES_MEDIUM)) {
            return EnvironmentCalculator.FIRE;
        }
        if (state.is(ModTags.Blocks.HEAT_SOURCES_LOW) && isLit(state)) {
            return EnvironmentCalculator.LIT_CAMPFIRE; // extinguished campfires are not heat sources
        }
        if (fluid.is(FluidTags.WATER)) {
            return EnvironmentCalculator.WATER;
        }
        if (state.is(ModTags.Blocks.COLD_SOURCES_HIGH)) {
            return EnvironmentCalculator.BLUE_ICE;
        }
        if (state.is(ModTags.Blocks.COLD_SOURCES_MEDIUM)) {
            return EnvironmentCalculator.PACKED_ICE;
        }
        if (state.is(ModTags.Blocks.COLD_SOURCES_LOW)) {
            return EnvironmentCalculator.ICE;
        }
        return SourceEffect.NONE;
    }

    /** Blocks without a LIT property count as lit; campfires only while lit. */
    private static boolean isLit(BlockState state) {
        return !state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT);
    }
}
