package terraformoss.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import terraformoss.registry.ModRecipes;
import terraformoss.registry.ModTags;

/**
 * Shapeless crafting recipe that uses a crafting tool (Phase 6, e.g. the hammer) without consuming it: the tool
 * comes back as the crafting remainder with 1 more damage, or breaks (nothing comes back) when that was its last
 * durability. Same JSON as {@code minecraft:crafting_shapeless}, with {@code "type": "terraformoss:crafting_shapeless_tool"}.
 *
 * <p>Tools are the items in {@code #terraformoss:crafting_tools}. The remainder is a full copy of the stack, so
 * enchantments, the custom name and every other data component are kept. Vanilla calls
 * {@link #getRemainingItems} only when a craft is actually taken (also once per item for shift-click), so a craft
 * that does not happen costs nothing.
 *
 * <p>Deliberately not done through {@code Item#getCraftingRemainingItem}: that would also apply to every other
 * recipe containing the tool, including the vanilla tool-repair recipe, which would then duplicate tools.
 */
public final class ToolCraftingRecipe extends ShapelessRecipe {
    /** Damage per craft (provisional). Unbreaking is not applied. */
    public static final int DAMAGE_PER_CRAFT = 1;

    public ToolCraftingRecipe(ShapelessRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.getResultItem(null), recipe.getIngredients());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(ModTags.Items.CRAFTING_TOOLS)) {
                remaining.set(i, damaged(stack));
            }
        }
        return remaining;
    }

    /** A copy with {@link #DAMAGE_PER_CRAFT} more damage; empty when that breaks it. Non-damageable: unchanged copy. */
    public static ItemStack damaged(ItemStack tool) {
        ItemStack copy = tool.copyWithCount(1);
        if (!copy.isDamageableItem()) {
            return copy;
        }
        int damage = copy.getDamageValue() + DAMAGE_PER_CRAFT;
        if (damage >= copy.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        copy.setDamageValue(damage);
        return copy;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.TOOL_CRAFTING_SERIALIZER.get();
    }

    /** Reuses the vanilla shapeless codecs (validation included) and wraps the result. */
    public static final class Serializer implements RecipeSerializer<ToolCraftingRecipe> {
        private static final MapCodec<ToolCraftingRecipe> CODEC = RecipeSerializer.SHAPELESS_RECIPE.codec()
                .xmap(ToolCraftingRecipe::new, recipe -> recipe);
        private static final StreamCodec<RegistryFriendlyByteBuf, ToolCraftingRecipe> STREAM_CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(ToolCraftingRecipe::new, recipe -> recipe);

        @Override
        public MapCodec<ToolCraftingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ToolCraftingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
