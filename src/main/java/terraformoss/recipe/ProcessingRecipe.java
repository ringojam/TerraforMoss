package terraformoss.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import terraformoss.core.environment.EnvironmentCondition;

/**
 * Single-input, single-output machine recipe driven by MoE. One record and one serializer class for every
 * {@link ProcessingKind}; the kind decides the recipe type ({@code terraformoss:pressing / grinding / forming}).
 * Data driven: {@code data/<ns>/recipe/<kind>/*.json}
 *
 * <pre>{@code
 * {
 *   "type": "terraformoss:pressing",                          // or grinding / forming
 *   "ingredient": { "item": "terraformoss:moss_ball" },      // any Ingredient, e.g. { "tag": "..." }
 *   "input_count": 1,                                         // >= 1
 *   "result": { "id": "terraformoss:moss_plate", "count": 1 },  // non-empty, count 1..max stack
 *   "required_moe": 32,                                       // μMoE, >= 1 (legacy name: required_work)
 *   "environment": {                                          // optional (Phase 5); every bound optional
 *     "min_temperature": "warm", "max_temperature": "hot",    // freezing cold cool normal warm hot scorching
 *     "min_humidity": "arid", "max_humidity": "normal"        // arid dry normal humid saturated (inclusive)
 *   }
 * }
 * }</pre>
 * A recipe without "environment" ({@link EnvironmentCondition#NONE}) never looks at the environment.
 *
 * Uses vanilla {@link SingleRecipeInput}. A machine with several inputs will need its own RecipeInput.
 */
public record ProcessingRecipe(ProcessingKind kind, Ingredient ingredient, int inputCount, ItemStack result,
                               long requiredMoe, EnvironmentCondition environment) implements Recipe<SingleRecipeInput> {

    /** Recipe without environment condition. */
    public ProcessingRecipe(ProcessingKind kind, Ingredient ingredient, int inputCount, ItemStack result,
                            long requiredMoe) {
        this(kind, ingredient, inputCount, result, requiredMoe, EnvironmentCondition.NONE);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item()) && input.item().getCount() >= inputCount;
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    /** Machine recipes stay out of the vanilla recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return kind.serializer();
    }

    @Override
    public RecipeType<?> getType() {
        return kind.recipeType();
    }

    /** One instance per kind; the kind is not part of the JSON (it is implied by "type"). */
    public static final class Serializer implements RecipeSerializer<ProcessingRecipe> {
        private final MapCodec<ProcessingRecipe> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, ProcessingRecipe> streamCodec;

        public Serializer(ProcessingKind kind) {
            // Ingredient.CODEC_NONEMPTY rejects empty inputs; RecipeCodecs.RESULT rejects air, unknown ids, bad counts.
            this.codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ProcessingRecipe::ingredient),
                    ExtraCodecs.POSITIVE_INT.fieldOf("input_count").forGetter(ProcessingRecipe::inputCount),
                    RecipeCodecs.RESULT.fieldOf("result").forGetter(ProcessingRecipe::result),
                    RecipeCodecs.REQUIRED_MOE.forGetter(ProcessingRecipe::requiredMoe),
                    RecipeCodecs.ENVIRONMENT.optionalFieldOf("environment", EnvironmentCondition.NONE)
                            .forGetter(ProcessingRecipe::environment)
            ).apply(instance, (ingredient, count, result, moe, environment) ->
                    new ProcessingRecipe(kind, ingredient, count, result, moe, environment)));
            this.streamCodec = StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC, ProcessingRecipe::ingredient,
                    ByteBufCodecs.VAR_INT, ProcessingRecipe::inputCount,
                    ItemStack.STREAM_CODEC, ProcessingRecipe::result,
                    ByteBufCodecs.VAR_LONG, ProcessingRecipe::requiredMoe,
                    RecipeCodecs.ENVIRONMENT_STREAM_CODEC, ProcessingRecipe::environment,
                    (ingredient, count, result, moe, environment) ->
                            new ProcessingRecipe(kind, ingredient, count, result, moe, environment));
        }

        @Override
        public MapCodec<ProcessingRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ProcessingRecipe> streamCodec() {
            return streamCodec;
        }
    }
}
