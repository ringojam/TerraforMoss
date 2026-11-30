package terraformoss.registry;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;
import terraformoss.recipe.CuttingRecipe;
import terraformoss.recipe.DryingRecipe;
import terraformoss.recipe.EnvironmentalRecipe;
import terraformoss.recipe.ProcessingKind;
import terraformoss.recipe.ProcessingRecipe;
import terraformoss.recipe.ToolCraftingRecipe;

/**
 * Minecraft-side recipe types and serializers: {@code terraformoss:pressing / grinding / forming}, one per
 * {@link ProcessingKind}; {@code terraformoss:environmental_transformation} (Phase 6); the crafting serializer
 * {@code terraformoss:crafting_shapeless_tool} (vanilla crafting type). JEI has its own, separate RecipeType objects.
 */
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, Terraformoss.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Terraformoss.MOD_ID);

    private static final Map<ProcessingKind, DeferredHolder<RecipeType<?>, RecipeType<ProcessingRecipe>>> TYPES =
            new EnumMap<>(ProcessingKind.class);
    private static final Map<ProcessingKind, DeferredHolder<RecipeSerializer<?>, ProcessingRecipe.Serializer>> SERIALIZERS =
            new EnumMap<>(ProcessingKind.class);

    static {
        for (ProcessingKind kind : ProcessingKind.values()) {
            TYPES.put(kind, RECIPE_TYPES.register(kind.getName(),
                    () -> RecipeType.simple(Terraformoss.id(kind.getName()))));
            SERIALIZERS.put(kind, RECIPE_SERIALIZERS.register(kind.getName(), () -> new ProcessingRecipe.Serializer(kind)));
        }
    }

    /** Environmental transformation of placed blocks (Phase 6). Separate from the MoE processing types. */
    public static final String ENVIRONMENTAL_TRANSFORMATION_NAME = "environmental_transformation";
    public static final DeferredHolder<RecipeType<?>, RecipeType<EnvironmentalRecipe>> ENVIRONMENTAL_TRANSFORMATION =
            RECIPE_TYPES.register(ENVIRONMENTAL_TRANSFORMATION_NAME,
                    () -> RecipeType.simple(Terraformoss.id(ENVIRONMENTAL_TRANSFORMATION_NAME)));
    public static final DeferredHolder<RecipeSerializer<?>, EnvironmentalRecipe.Serializer>
            ENVIRONMENTAL_TRANSFORMATION_SERIALIZER =
            RECIPE_SERIALIZERS.register(ENVIRONMENTAL_TRANSFORMATION_NAME, EnvironmentalRecipe.Serializer::new);

    /** Drying rack (Phase 7). */
    public static final String DRYING_NAME = "drying";
    public static final DeferredHolder<RecipeType<?>, RecipeType<DryingRecipe>> DRYING =
            RECIPE_TYPES.register(DRYING_NAME, () -> RecipeType.simple(Terraformoss.id(DRYING_NAME)));
    public static final DeferredHolder<RecipeSerializer<?>, DryingRecipe.Serializer> DRYING_SERIALIZER =
            RECIPE_SERIALIZERS.register(DRYING_NAME, DryingRecipe.Serializer::new);

    /** Cutting board (Phase 7). */
    public static final String CUTTING_NAME = "cutting";
    public static final DeferredHolder<RecipeType<?>, RecipeType<CuttingRecipe>> CUTTING =
            RECIPE_TYPES.register(CUTTING_NAME, () -> RecipeType.simple(Terraformoss.id(CUTTING_NAME)));
    public static final DeferredHolder<RecipeSerializer<?>, CuttingRecipe.Serializer> CUTTING_SERIALIZER =
            RECIPE_SERIALIZERS.register(CUTTING_NAME, CuttingRecipe.Serializer::new);

    /** Shapeless crafting with a tool that is damaged instead of consumed (hammer). Recipe type: vanilla crafting. */
    public static final DeferredHolder<RecipeSerializer<?>, ToolCraftingRecipe.Serializer> TOOL_CRAFTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("crafting_shapeless_tool", ToolCraftingRecipe.Serializer::new);

    private ModRecipes() {
    }

    public static RecipeType<ProcessingRecipe> type(ProcessingKind kind) {
        return TYPES.get(kind).get();
    }

    public static RecipeSerializer<ProcessingRecipe> serializer(ProcessingKind kind) {
        return SERIALIZERS.get(kind).get();
    }
}
