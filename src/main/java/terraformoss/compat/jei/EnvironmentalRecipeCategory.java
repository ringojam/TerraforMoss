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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.recipe.EnvironmentalRecipe;
import terraformoss.registry.ModRecipes;

/**
 * "Environmental Transformation" (Phase 6): input block → result block, required temperature / humidity, the
 * random-tick note, the chance and the theoretical mean time. Everything is read from the recipe (the same
 * objects the random tick uses, via {@code EnvironmentalRecipes#effective}). No catalyst: there is no machine.
 */
final class EnvironmentalRecipeCategory extends AbstractRecipeCategory<RecipeHolder<EnvironmentalRecipe>> {
    static final RecipeType<RecipeHolder<EnvironmentalRecipe>> TYPE =
            RecipeType.createRecipeHolderType(Terraformoss.id(ModRecipes.ENVIRONMENTAL_TRANSFORMATION_NAME));

    private static final int WIDTH = 150;
    private static final int TEXT_Y = 22;
    private static final int HEIGHT = TEXT_Y + RandomTickRecipeLines.LINES * RandomTickRecipeLines.LINE;

    EnvironmentalRecipeCategory(IGuiHelper guiHelper, ItemLike icon) {
        super(TYPE, Component.translatable(TranslationKeys.JEI_ENVIRONMENTAL_TRANSFORMATION),
                guiHelper.createDrawableItemLike(icon), WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<EnvironmentalRecipe> holder, IFocusGroup focuses) {
        builder.addInputSlot(35, 1).setStandardSlotBackground().addItemStack(new ItemStack(holder.value().input()));
        builder.addOutputSlot(97, 1).setOutputSlotBackground().addItemStack(new ItemStack(holder.value().result()));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<EnvironmentalRecipe> holder,
                                   IFocusGroup focuses) {
        EnvironmentalRecipe recipe = holder.value();
        builder.addRecipeArrowWidget().setPosition(63, 1);
        RandomTickRecipeLines.add(builder, WIDTH, TEXT_Y, recipe.environment(), recipe.chance(),
                Component.translatable(TranslationKeys.JEI_ENVIRONMENTAL_RANDOM_TICK),
                TranslationKeys.JEI_ENVIRONMENTAL_AVERAGE);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<EnvironmentalRecipe> holder,
                           IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
        RandomTickRecipeLines.averageTooltip(tooltip, TEXT_Y, mouseY);
    }
}
