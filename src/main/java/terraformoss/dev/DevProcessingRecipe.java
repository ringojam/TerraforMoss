package terraformoss.dev;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * Minimal data-driven processing recipe used only to verify the JEI integration path.
 *
 * <p>The same instance (loaded by the vanilla RecipeManager and synced to clients) is used by game logic
 * and by the JEI category, so recipe contents are never duplicated for display.
 *
 * @param input          input ingredient with count
 * @param result         output stack
 * @param processingTime processing time in ticks
 */
public record DevProcessingRecipe(SizedIngredient input, ItemStack result, int processingTime)
        implements Recipe<SingleRecipeInput> {

    @Override
    public boolean matches(SingleRecipeInput recipeInput, Level level) {
        return input.test(recipeInput.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput recipeInput, HolderLookup.Provider registries) {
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
    public boolean isSpecial() {
        // Keeps it out of the vanilla recipe book.
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return DevContent.DEV_PROCESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return DevContent.DEV_PROCESSING_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<DevProcessingRecipe> {
        private static final MapCodec<DevProcessingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                SizedIngredient.FLAT_CODEC.fieldOf("input").forGetter(DevProcessingRecipe::input),
                ItemStack.CODEC.fieldOf("result").forGetter(DevProcessingRecipe::result),
                ExtraCodecs.POSITIVE_INT.fieldOf("processing_time").forGetter(DevProcessingRecipe::processingTime)
        ).apply(instance, DevProcessingRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, DevProcessingRecipe> STREAM_CODEC = StreamCodec.composite(
                SizedIngredient.STREAM_CODEC, DevProcessingRecipe::input,
                ItemStack.STREAM_CODEC, DevProcessingRecipe::result,
                ByteBufCodecs.VAR_INT, DevProcessingRecipe::processingTime,
                DevProcessingRecipe::new);

        @Override
        public MapCodec<DevProcessingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DevProcessingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
