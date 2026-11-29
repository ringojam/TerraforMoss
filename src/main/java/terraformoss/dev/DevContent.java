package terraformoss.dev;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;

/**
 * Development-only verification content. NOT part of the game.
 *
 * <p>Registered only in development environments ({@code FMLEnvironment.production == false}), and the
 * recipe data under {@code data/terraformoss/recipe/dev/} is excluded from the built jar (see build.gradle).
 * It exists to verify the custom-processing-recipe → JEI category pipeline (Phase 0).
 */
public final class DevContent {
    public static final boolean ENABLED = !FMLEnvironment.production;

    /** Recipe ids of dev recipes live under this path prefix; build.gradle excludes it from the jar. */
    public static final String RECIPE_PATH_PREFIX = "dev/";

    public static final String JEI_CATEGORY_TITLE_KEY = "jei." + Terraformoss.MOD_ID + ".dev_processing";
    public static final String JEI_PROCESSING_TIME_KEY = "jei." + Terraformoss.MOD_ID + ".processing_time";

    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, Terraformoss.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Terraformoss.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<DevProcessingRecipe>> DEV_PROCESSING_TYPE =
            RECIPE_TYPES.register("dev_processing", () -> RecipeType.simple(Terraformoss.id("dev_processing")));

    public static final DeferredHolder<RecipeSerializer<?>, DevProcessingRecipe.Serializer> DEV_PROCESSING_SERIALIZER =
            RECIPE_SERIALIZERS.register("dev_processing", DevProcessingRecipe.Serializer::new);

    private DevContent() {
    }

    public static void register(IEventBus modEventBus) {
        if (ENABLED) {
            RECIPE_TYPES.register(modEventBus);
            RECIPE_SERIALIZERS.register(modEventBus);
        }
    }
}
