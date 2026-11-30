package terraformoss.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import terraformoss.content.block.EnvironmentalTransformBlock;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.RandomTickChance;
import terraformoss.registry.ModRecipes;

/**
 * Environmental transformation (Phase 6): a placed {@code input} block becomes {@code result} on a random tick when
 * the environment at its position meets {@code environment}. No MoE, no progress. Separate recipe type from the
 * MoE processing recipes. Data driven: {@code data/<ns>/recipe/environmental_transformation/*.json}
 *
 * <pre>{@code
 * {
 *   "type": "terraformoss:environmental_transformation",
 *   "input": "terraformoss:mossy_clay",            // a block that random-ticks for transformations
 *   "result": "terraformoss:altered_mossy_clay",   // any block except air, different from the input
 *   "environment": { "min_temperature": "hot", "min_humidity": "humid" },  // same format as processing; >= 1 bound
 *   "chance": 1.0                                  // per random tick, 0 < chance <= 1
 * }
 * }</pre>
 * The input must be an {@link EnvironmentalTransformBlock} (only those random-tick for transformations); other
 * blocks are rejected so a recipe can never silently do nothing. Several recipes for the same input are not
 * chosen between: see {@link EnvironmentalRecipes}.
 */
public record EnvironmentalRecipe(Block input, Block result, EnvironmentCondition environment, float chance)
        implements Recipe<EnvironmentalRecipe.BlockInput> {

    /** Recipe input: the placed block state. Not an item container (size 0). */
    public record BlockInput(BlockState state) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public int size() {
            return 0;
        }
    }

    /** Whether a random tick with the uniform roll {@code roll} in [0, 1) tries the transformation. */
    public boolean passesChance(float roll) {
        return RandomTickChance.passes(chance, roll);
    }

    @Override
    public boolean matches(BlockInput input, Level level) {
        return input.state().is(this.input);
    }

    @Override
    public ItemStack assemble(BlockInput input, HolderLookup.Provider registries) {
        return new ItemStack(result);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    /** The result block's item (display only, e.g. JEI). */
    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(result);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, Ingredient.of(input));
    }

    /** Not a crafting recipe: stays out of the vanilla recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ENVIRONMENTAL_TRANSFORMATION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ENVIRONMENTAL_TRANSFORMATION.get();
    }

    // ---- Codecs -------------------------------------------------------------------------------------

    /** Unknown ids are rejected by the registry codec; the input must random-tick for transformations. */
    private static final Codec<Block> INPUT = BuiltInRegistries.BLOCK.byNameCodec().validate(block ->
            block instanceof EnvironmentalTransformBlock ? DataResult.success(block)
                    : DataResult.error(() -> "Block " + BuiltInRegistries.BLOCK.getKey(block)
                    + " cannot transform by environment (not an environmental transform block)"));

    private static final Codec<Block> RESULT = BuiltInRegistries.BLOCK.byNameCodec().validate(block ->
            !block.defaultBlockState().isAir() ? DataResult.success(block)
                    : DataResult.error(() -> "Result must not be air"));

    public static final MapCodec<EnvironmentalRecipe> CODEC = RecordCodecBuilder.<EnvironmentalRecipe>mapCodec(
            instance -> instance.group(
                    INPUT.fieldOf("input").forGetter(EnvironmentalRecipe::input),
                    RESULT.fieldOf("result").forGetter(EnvironmentalRecipe::result),
                    RecipeCodecs.RESTRICTED_ENVIRONMENT.fieldOf("environment").forGetter(EnvironmentalRecipe::environment),
                    RecipeCodecs.CHANCE.fieldOf("chance").forGetter(EnvironmentalRecipe::chance)
            ).apply(instance, EnvironmentalRecipe::new)).validate(recipe -> recipe.input() != recipe.result()
            ? DataResult.success(recipe)
            : DataResult.error(() -> "Input and result are the same block"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EnvironmentalRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.BLOCK), EnvironmentalRecipe::input,
            ByteBufCodecs.registry(Registries.BLOCK), EnvironmentalRecipe::result,
            RecipeCodecs.ENVIRONMENT_STREAM_CODEC, EnvironmentalRecipe::environment,
            ByteBufCodecs.FLOAT, EnvironmentalRecipe::chance,
            EnvironmentalRecipe::new);

    public static final class Serializer implements RecipeSerializer<EnvironmentalRecipe> {
        @Override
        public MapCodec<EnvironmentalRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EnvironmentalRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
