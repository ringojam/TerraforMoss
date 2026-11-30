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
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import terraformoss.registry.ModRecipes;

/**
 * Cutting on the cutting board (Phase 7): right-clicking the board with a matching tool turns the held item into
 * {@code result} at once and damages the tool by {@code tool_damage}. {@code data/<ns>/recipe/cutting/*.json}
 *
 * <pre>{@code
 * {
 *   "type": "terraformoss:cutting",
 *   "ingredient": { "item": "terraformoss:moss_ball" },
 *   "tool": { "tag": "terraformoss:knives" },          // any Ingredient: an item or an item tag
 *   "result": { "id": "terraformoss:moss_fiber", "count": 2 },
 *   "tool_damage": 1                                   // >= 0, optional (default 1)
 * }
 * }</pre>
 * The board holds one item, so the input is always 1 item. Several recipes matching the same item and tool are
 * ambiguous and nothing is cut (see {@link StationRecipes}).
 */
public record CuttingRecipe(Ingredient ingredient, Ingredient tool, ItemStack result, int toolDamage)
        implements Recipe<CuttingRecipe.Input> {
    public static final int DEFAULT_TOOL_DAMAGE = 1;

    /** The item on the board and the tool in the player's hand. */
    public record Input(ItemStack item, ItemStack tool) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return switch (index) {
                case 0 -> item;
                case 1 -> tool;
                default -> throw new IllegalArgumentException("No item for index " + index);
            };
        }

        @Override
        public int size() {
            return 2;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return ingredient.test(input.item()) && tool.test(input.tool());
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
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
        return NonNullList.of(Ingredient.EMPTY, ingredient, tool);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.CUTTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.CUTTING.get();
    }

    public static final MapCodec<CuttingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CuttingRecipe::ingredient),
            Ingredient.CODEC_NONEMPTY.fieldOf("tool").forGetter(CuttingRecipe::tool),
            RecipeCodecs.RESULT.fieldOf("result").forGetter(CuttingRecipe::result),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("tool_damage", DEFAULT_TOOL_DAMAGE)
                    .forGetter(CuttingRecipe::toolDamage)
    ).apply(instance, CuttingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CuttingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CuttingRecipe::ingredient,
            Ingredient.CONTENTS_STREAM_CODEC, CuttingRecipe::tool,
            ItemStack.STREAM_CODEC, CuttingRecipe::result,
            ByteBufCodecs.VAR_INT, CuttingRecipe::toolDamage,
            CuttingRecipe::new);

    public static final class Serializer implements RecipeSerializer<CuttingRecipe> {
        @Override
        public MapCodec<CuttingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CuttingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
