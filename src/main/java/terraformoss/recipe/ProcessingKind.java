package terraformoss.recipe;

import java.util.Locale;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import terraformoss.registry.ModRecipes;

/**
 * Processing kinds (= Minecraft recipe types {@code terraformoss:<name>}). A machine runs exactly one kind,
 * so the same input can be processed differently by different machines.
 */
public enum ProcessingKind {
    PRESSING,
    GRINDING,
    FORMING;

    private final String name = name().toLowerCase(Locale.ROOT);

    /** Registry path of the recipe type / serializer and the recipe folder: {@code recipe/<name>/}. */
    public String getName() {
        return name;
    }

    public RecipeType<ProcessingRecipe> recipeType() {
        return ModRecipes.type(this);
    }

    public RecipeSerializer<ProcessingRecipe> serializer() {
        return ModRecipes.serializer(this);
    }
}
