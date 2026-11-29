package terraformoss.compat.jei;

import java.util.Arrays;
import java.util.Locale;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import terraformoss.Terraformoss;
import terraformoss.dev.DevContent;
import terraformoss.dev.DevProcessingRecipe;

/**
 * JEI category for the development-only verification recipe. Template for future processing categories.
 *
 * <p>Note: {@link #TYPE} is JEI's {@code mezz.jei.api.recipe.RecipeType}, distinct from Minecraft's
 * {@code net.minecraft.world.item.crafting.RecipeType} ({@link DevContent#DEV_PROCESSING_TYPE}).
 */
final class DevProcessingCategory extends AbstractRecipeCategory<RecipeHolder<DevProcessingRecipe>> {
    static final RecipeType<RecipeHolder<DevProcessingRecipe>> TYPE =
            RecipeType.createRecipeHolderType(Terraformoss.id("dev_processing"));

    private static final int WIDTH = 100;
    private static final int HEIGHT = 34;

    DevProcessingCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable(DevContent.JEI_CATEGORY_TITLE_KEY),
                guiHelper.createDrawableItemLike(Items.CRAFTING_TABLE), WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<DevProcessingRecipe> holder, IFocusGroup focuses) {
        DevProcessingRecipe recipe = holder.value();
        builder.addInputSlot(10, 1)
                .setStandardSlotBackground()
                .addItemStacks(Arrays.asList(recipe.input().getItems())); // stacks already carry the count
        builder.addOutputSlot(72, 1)
                .setOutputSlotBackground()
                .addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<DevProcessingRecipe> holder,
                                   IFocusGroup focuses) {
        int ticks = holder.value().processingTime();
        builder.addAnimatedRecipeArrowWidget(ticks).setPosition(38, 1);
        String seconds = String.format(Locale.ROOT, "%.1f", ticks / 20.0);
        builder.addText(Component.translatable(DevContent.JEI_PROCESSING_TIME_KEY, ticks, seconds), WIDTH, 10)
                .setPosition(0, HEIGHT - 10, WIDTH, 10, HorizontalAlignment.CENTER, VerticalAlignment.BOTTOM)
                .setColor(0xFF808080);
    }
}
