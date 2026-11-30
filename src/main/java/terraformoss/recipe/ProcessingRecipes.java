package terraformoss.recipe;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Recipe lookups shared by the machine (server) and its GUI (client). Both sides call the same code on the same
 * synced recipes, so the candidate lists are identical, which lets the GUI address a candidate by its index.
 */
public final class ProcessingRecipes {
    private ProcessingRecipes() {
    }

    /**
     * Recipes of {@code kind} whose ingredient accepts {@code input}, ignoring the stack size (recipes needing more
     * items than present are candidates too). Sorted by recipe id for a stable order. Empty input → empty list.
     */
    public static List<RecipeHolder<ProcessingRecipe>> candidates(RecipeManager recipes, ProcessingKind kind,
                                                                  ItemStack input) {
        if (input.isEmpty()) {
            return List.of();
        }
        return recipes.getAllRecipesFor(kind.recipeType()).stream()
                .filter(holder -> holder.value().ingredient().test(input))
                .sorted(Comparator.comparing(holder -> holder.id().toString()))
                .toList();
    }

    /** The recipe {@code id} if it exists and is of {@code kind}. */
    @SuppressWarnings("unchecked") // the type check makes the cast safe
    public static Optional<RecipeHolder<ProcessingRecipe>> byId(RecipeManager recipes, ProcessingKind kind,
                                                                ResourceLocation id) {
        return recipes.byKey(id)
                .filter(holder -> holder.value().getType() == kind.recipeType()
                        && holder.value() instanceof ProcessingRecipe)
                .map(holder -> (RecipeHolder<ProcessingRecipe>) holder);
    }
}
