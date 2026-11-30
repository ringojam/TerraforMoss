package terraformoss.compat.jei;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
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
import terraformoss.core.energy.MoeUnits;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.environment.EnvironmentTexts;
import terraformoss.recipe.ProcessingKind;
import terraformoss.recipe.ProcessingRecipe;

/**
 * One JEI category class for every {@link ProcessingKind} (Pressing / Grinding / Forming): input × count →
 * output × count, "Required MoE: n μMoE", required temperature / humidity (if any) and an optional operation
 * hint. Displays the same recipe objects the machines use. JEI's RecipeType ({@link #type}) is distinct from
 * Minecraft's ({@code kind.recipeType()}).
 */
final class ProcessingRecipeCategory extends AbstractRecipeCategory<RecipeHolder<ProcessingRecipe>> {
    private static final Map<ProcessingKind, RecipeType<RecipeHolder<ProcessingRecipe>>> TYPES =
            new EnumMap<>(ProcessingKind.class);

    static {
        for (ProcessingKind kind : ProcessingKind.values()) {
            TYPES.put(kind, RecipeType.createRecipeHolderType(Terraformoss.id(kind.getName())));
        }
    }

    private static final int WIDTH = 140;
    /** Slots + "Required MoE". */
    private static final int BASE_HEIGHT = 34;
    /** Two lines for the environment condition (empty for recipes without one). */
    private static final int ENVIRONMENT_HEIGHT = 22;
    private static final int HINT_HEIGHT = 20;
    private static final int TEXT_COLOR = 0xFF606060;

    @Nullable
    private final Component hint;

    ProcessingRecipeCategory(IGuiHelper guiHelper, ProcessingKind kind, ItemLike machine, @Nullable Component hint) {
        super(type(kind), Component.translatable(TranslationKeys.jeiCategory(kind)),
                guiHelper.createDrawableItemLike(machine), WIDTH,
                BASE_HEIGHT + ENVIRONMENT_HEIGHT + (hint != null ? HINT_HEIGHT : 0));
        this.hint = hint;
    }

    static RecipeType<RecipeHolder<ProcessingRecipe>> type(ProcessingKind kind) {
        return TYPES.get(kind);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<ProcessingRecipe> holder, IFocusGroup focuses) {
        ProcessingRecipe recipe = holder.value();
        builder.addInputSlot(30, 1)
                .setStandardSlotBackground()
                .addItemStacks(Arrays.stream(recipe.ingredient().getItems())
                        .map(stack -> stack.copyWithCount(recipe.inputCount()))
                        .toList());
        builder.addOutputSlot(92, 1)
                .setOutputSlotBackground()
                .addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<ProcessingRecipe> holder,
                                   IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(58, 1);
        builder.addText(Component.translatable(TranslationKeys.JEI_REQUIRED_MOE,
                        MoeUnits.format(holder.value().requiredMoe())), WIDTH, 10)
                .setPosition(0, 22, WIDTH, 10, HorizontalAlignment.CENTER, VerticalAlignment.TOP)
                .setColor(TEXT_COLOR);
        // Environment condition, read from the recipe itself (nothing is hard-coded for JEI).
        EnvironmentCondition condition = holder.value().environment();
        int y = BASE_HEIGHT;
        Component temperature = EnvironmentTexts.range(condition.minTemperature(), condition.maxTemperature(),
                (TemperatureLevel level) -> EnvironmentTexts.name(level));
        if (temperature != null) {
            addLine(builder, Component.translatable(TranslationKeys.ENV_REQUIRED_TEMPERATURE, temperature), y);
            y += 11;
        }
        Component humidity = EnvironmentTexts.range(condition.minHumidity(), condition.maxHumidity(),
                (HumidityLevel level) -> EnvironmentTexts.name(level));
        if (humidity != null) {
            addLine(builder, Component.translatable(TranslationKeys.ENV_REQUIRED_HUMIDITY, humidity), y);
        }
        if (hint != null) {
            builder.addText(hint, WIDTH, HINT_HEIGHT)
                    .setPosition(0, BASE_HEIGHT + ENVIRONMENT_HEIGHT, WIDTH, HINT_HEIGHT, HorizontalAlignment.CENTER,
                            VerticalAlignment.TOP)
                    .setColor(TEXT_COLOR);
        }
    }

    private static void addLine(IRecipeExtrasBuilder builder, Component text, int y) {
        builder.addText(text, WIDTH, 10)
                .setPosition(0, y, WIDTH, 10, HorizontalAlignment.CENTER, VerticalAlignment.TOP)
                .setColor(TEXT_COLOR);
    }
}
