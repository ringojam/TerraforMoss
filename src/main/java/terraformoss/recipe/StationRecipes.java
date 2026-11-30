package terraformoss.recipe;

import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import terraformoss.registry.ModRecipes;

/**
 * Recipe lookups of the primitive stations (Phase 7: drying rack, cutting board). Exactly one matching recipe is
 * required: when several recipes match, the input is ambiguous and nothing happens (no hidden choice, same policy
 * as environmental transformations). Linear scans: there are few such recipes and lookups happen only on random
 * ticks of waiting racks / player clicks.
 */
public final class StationRecipes {
    private StationRecipes() {
    }

    /** The single drying recipe for {@code item}, if exactly one matches. */
    public static Optional<RecipeHolder<DryingRecipe>> drying(RecipeManager recipes, ItemStack item) {
        if (item.isEmpty()) {
            return Optional.empty();
        }
        return single(recipes.getAllRecipesFor(ModRecipes.DRYING.get()).stream()
                .filter(holder -> holder.value().ingredient().test(item))
                .toList());
    }

    /** The single cutting recipe for {@code item} with {@code tool}, if exactly one matches. */
    public static Optional<RecipeHolder<CuttingRecipe>> cutting(RecipeManager recipes, ItemStack item, ItemStack tool) {
        if (item.isEmpty() || tool.isEmpty()) {
            return Optional.empty();
        }
        CuttingRecipe.Input input = new CuttingRecipe.Input(item, tool);
        return single(recipes.getAllRecipesFor(ModRecipes.CUTTING.get()).stream()
                .filter(holder -> holder.value().matches(input, null))
                .toList());
    }

    private static <T> Optional<T> single(List<T> matches) {
        return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
    }
}
