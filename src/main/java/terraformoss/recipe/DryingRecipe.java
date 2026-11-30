package terraformoss.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.registry.ModRecipes;

/**
 * Drying on the drying rack (Phase 7): the held item becomes {@code result} on a random tick of the rack when the
 * environment meets {@code environment}. No MoE, no progress. {@code data/<ns>/recipe/drying/*.json}
 *
 * <pre>{@code
 * {
 *   "type": "terraformoss:drying",
 *   "ingredient": { "item": "terraformoss:moss_fiber" },
 *   "result": { "id": "terraformoss:dried_moss_fiber", "count": 1 },
 *   "environment": { "min_temperature": "hot", "max_humidity": "dry" },   // >= 1 bound (RecipeCodecs.ENVIRONMENT)
 *   "chance": 1.0                                                          // per random tick, 0 < chance <= 1
 * }
 * }</pre>
 * The rack holds one item, so the input is always 1 item. An item matching several drying recipes is ambiguous and
 * is not dried (see {@link StationRecipes}).
 */
public record DryingRecipe(Ingredient ingredient, ItemStack result, EnvironmentCondition environment, float chance)
        implements Recipe<SingleRecipeInput> {

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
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

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.DRYING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.DRYING.get();
    }

    public static final MapCodec<DryingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(DryingRecipe::ingredient),
            RecipeCodecs.RESULT.fieldOf("result").forGetter(DryingRecipe::result),
            RecipeCodecs.RESTRICTED_ENVIRONMENT.fieldOf("environment").forGetter(DryingRecipe::environment),
            RecipeCodecs.CHANCE.fieldOf("chance").forGetter(DryingRecipe::chance)
    ).apply(instance, DryingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DryingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, DryingRecipe::ingredient,
            ItemStack.STREAM_CODEC, DryingRecipe::result,
            RecipeCodecs.ENVIRONMENT_STREAM_CODEC, DryingRecipe::environment,
            ByteBufCodecs.FLOAT, DryingRecipe::chance,
            DryingRecipe::new);

    public static final class Serializer implements RecipeSerializer<DryingRecipe> {
        @Override
        public MapCodec<DryingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DryingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
