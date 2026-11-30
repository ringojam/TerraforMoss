package terraformoss.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.recipe.DryingRecipe;
import terraformoss.registry.ModRecipes;

/**
 * "Drying" (Phase 7): input → output on the drying rack, required temperature / humidity, chance per random tick
 * and the theoretical mean drying time. Recipes from the client RecipeManager (same objects the rack uses).
 * Catalyst: the drying rack.
 */
final class DryingRecipeCategory extends AbstractRecipeCategory<RecipeHolder<DryingRecipe>> {
    static final RecipeType<RecipeHolder<DryingRecipe>> TYPE =
            RecipeType.createRecipeHolderType(Terraformoss.id(ModRecipes.DRYING_NAME));

    private static final int WIDTH = 150;
    private static final int TEXT_Y = 22;
    private static final int HEIGHT = TEXT_Y + RandomTickRecipeLines.LINES * RandomTickRecipeLines.LINE;

    DryingRecipeCategory(IGuiHelper guiHelper, ItemLike rack) {
        super(TYPE, Component.translatable(TranslationKeys.JEI_DRYING), guiHelper.createDrawableItemLike(rack),
                WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<DryingRecipe> holder, IFocusGroup focuses) {
        builder.addInputSlot(35, 1).setStandardSlotBackground().addIngredients(holder.value().ingredient());
        builder.addOutputSlot(97, 1).setOutputSlotBackground().addItemStack(holder.value().result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<DryingRecipe> holder,
                                   IFocusGroup focuses) {
        DryingRecipe recipe = holder.value();
        builder.addRecipeArrowWidget().setPosition(63, 1);
        RandomTickRecipeLines.add(builder, WIDTH, TEXT_Y, recipe.environment(), recipe.chance(),
                Component.translatable(TranslationKeys.JEI_DRYING_RANDOM_TICK), TranslationKeys.JEI_DRYING_AVERAGE);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<DryingRecipe> holder, IRecipeSlotsView recipeSlotsView,
                           double mouseX, double mouseY) {
        RandomTickRecipeLines.averageTooltip(tooltip, TEXT_Y, mouseY);
    }
}
