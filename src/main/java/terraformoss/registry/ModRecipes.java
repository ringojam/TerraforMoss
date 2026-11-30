package terraformoss.registry;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;
import terraformoss.recipe.ProcessingKind;
import terraformoss.recipe.ProcessingRecipe;

/**
 * Minecraft-side recipe types and serializers: {@code terraformoss:pressing / grinding / forming}, one per
 * {@link ProcessingKind} (JEI has its own, separate RecipeType objects).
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

    private ModRecipes() {
    }

    public static RecipeType<ProcessingRecipe> type(ProcessingKind kind) {
        return TYPES.get(kind).get();
    }

    public static RecipeSerializer<ProcessingRecipe> serializer(ProcessingKind kind) {
        return SERIALIZERS.get(kind).get();
    }
}
