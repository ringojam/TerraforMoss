package terraformoss.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.recipe.CuttingRecipe;
import terraformoss.registry.ModRecipes;

/**
 * "Cutting" (Phase 7): input → output on the cutting board, the required tool (every item of the recipe's tool
 * ingredient, e.g. #terraformoss:knives) and the tool durability used. Recipes from the client RecipeManager.
 * Catalyst: the cutting board.
 */
final class CuttingRecipeCategory extends AbstractRecipeCategory<RecipeHolder<CuttingRecipe>> {
    static final RecipeType<RecipeHolder<CuttingRecipe>> TYPE =
            RecipeType.createRecipeHolderType(Terraformoss.id(ModRecipes.CUTTING_NAME));

    private static final int WIDTH = 150;
    private static final int TEXT_Y = 22;
    private static final int HEIGHT = TEXT_Y + 2 * RandomTickRecipeLines.LINE;

    CuttingRecipeCategory(IGuiHelper guiHelper, ItemLike board) {
        super(TYPE, Component.translatable(TranslationKeys.JEI_CUTTING), guiHelper.createDrawableItemLike(board),
                WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CuttingRecipe> holder, IFocusGroup focuses) {
        CuttingRecipe recipe = holder.value();
        builder.addInputSlot(25, 1).setStandardSlotBackground().addIngredients(recipe.ingredient());
        // The tool is needed but not consumed (only damaged).
        builder.addSlot(RecipeIngredientRole.CATALYST, 49, 1).setStandardSlotBackground()
                .addIngredients(recipe.tool());
        builder.addOutputSlot(107, 1).setOutputSlotBackground().addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<CuttingRecipe> holder,
                                   IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(75, 1);
        RandomTickRecipeLines.line(builder, WIDTH, Component.translatable(TranslationKeys.JEI_CUTTING_TOOL), TEXT_Y);
        RandomTickRecipeLines.line(builder, WIDTH, Component.translatable(TranslationKeys.JEI_CUTTING_TOOL_DAMAGE,
                holder.value().toolDamage()), TEXT_Y + RandomTickRecipeLines.LINE);
    }
}
