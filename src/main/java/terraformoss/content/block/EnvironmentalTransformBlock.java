package terraformoss.content.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import terraformoss.environment.EnvironmentalTransformation;

/**
 * A placed block that changes into another block when its environment matches an
 * {@code terraformoss:environmental_transformation} recipe (Phase 6). One class for every such block: what it
 * becomes, under which environment and how likely, is data ({@code EnvironmentalRecipe}); the shared logic is
 * {@link EnvironmentalTransformation}.
 *
 * <p>Driven by vanilla random ticks only: no block entity, no scheduled tick, nothing stored. Register it with
 * {@code Properties#randomTicks()}; result blocks without a recipe of their own should be plain blocks without
 * random ticks.
 */
public class EnvironmentalTransformBlock extends Block {
    public static final MapCodec<EnvironmentalTransformBlock> CODEC = simpleCodec(EnvironmentalTransformBlock::new);

    public EnvironmentalTransformBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        EnvironmentalTransformation.tryTransform(level, pos, state, random);
    }
}
