package terraformoss.environment;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import terraformoss.core.environment.EnvironmentCalculator.EnvironmentBreakdown;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.RandomTickChance;
import terraformoss.recipe.EnvironmentalRecipe;
import terraformoss.recipe.EnvironmentalRecipes;

/**
 * The single implementation of environmental transformation (Phase 6), called from the random tick of every
 * {@code EnvironmentalTransformBlock}. Server only. The check part ({@link #evaluate}) is shared with the drying
 * rack (Phase 7), which converts its held item instead of the block.
 *
 * <pre>
 * recipe for this block? → chance roll → EnvironmentSampler (only after a successful roll)
 *   → complete? → condition met? → replace the block (no drops)
 * </pre>
 * Uses {@link EnvironmentSampler} directly (no {@code EnvironmentCache}: random ticks are rare and a block has
 * nowhere to keep one). Never loads chunks: an incomplete environment never transforms.
 */
public final class EnvironmentalTransformation {
    /** Outcome of one attempt (for tests and debugging). TRANSFORMED: chance and environment met, change applied. */
    public enum Result {
        NO_RECIPE,
        CHANCE_FAILED,
        ENVIRONMENT_INCOMPLETE,
        CONDITION_UNMET,
        TRANSFORMED
    }

    private EnvironmentalTransformation() {
    }

    /** Random-tick entry point: looks up the recipe of {@code state}'s block and tries it with one random roll. */
    public static Result tryTransform(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        Optional<RecipeHolder<EnvironmentalRecipe>> recipe = EnvironmentalRecipes.forBlock(level, state.getBlock());
        if (recipe.isEmpty()) {
            return Result.NO_RECIPE;
        }
        return apply(level, pos, recipe.get().value(), random.nextFloat());
    }

    /** Tries {@code recipe} at {@code pos} with the given roll in [0, 1). */
    public static Result apply(ServerLevel level, BlockPos pos, EnvironmentalRecipe recipe, float roll) {
        Result result = evaluate(level, pos, recipe.environment(), recipe.chance(), roll);
        if (result == Result.TRANSFORMED) {
            // setBlock (not destroyBlock): the old block drops nothing.
            level.setBlock(pos, recipe.result().defaultBlockState(), Block.UPDATE_ALL);
        }
        return result;
    }

    /**
     * The shared check, without changing anything: chance roll first (a failed roll does not sample the
     * environment), then {@link EnvironmentSampler} at {@code pos} (never loads chunks), completeness and the
     * condition. {@link Result#TRANSFORMED} means "everything met, the caller applies its change".
     */
    public static Result evaluate(ServerLevel level, BlockPos pos, EnvironmentCondition condition, float chance,
                                  float roll) {
        if (!RandomTickChance.passes(chance, roll)) {
            return Result.CHANCE_FAILED;
        }
        EnvironmentBreakdown environment = EnvironmentSampler.sample(level, pos);
        if (!environment.complete()) {
            return Result.ENVIRONMENT_INCOMPLETE;
        }
        return condition.test(environment.result()) ? Result.TRANSFORMED : Result.CONDITION_UNMET;
    }
}
