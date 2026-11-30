package terraformoss.recipe;

import com.mojang.logging.LogUtils;
import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import org.slf4j.Logger;
import terraformoss.registry.ModRecipes;

/**
 * Lookup of environmental transformation recipes by input block, shared by the random-tick logic (server) and JEI
 * (client), so both see exactly the same effective recipes.
 *
 * <p><b>Several recipes for one input block</b> are never chosen between: all of them are disabled (none applies,
 * none is shown in JEI) and an error naming the recipe ids is logged. Fix the data so that each input has exactly
 * one recipe.
 *
 * <p>The server index is built once per {@link RecipeManager} instance. The server creates a new RecipeManager on
 * every datapack reload ({@code /reload}, world start), so the index is rebuilt automatically after a reload; it
 * is held through a weak reference and never keeps an old manager alive. The client's manager is updated in
 * place, so client code (JEI) uses {@link #effective(RecipeManager)}, which is never cached.
 */
public final class EnvironmentalRecipes {
    private static final Logger LOGGER = LogUtils.getLogger();

    private record Index(WeakReference<RecipeManager> manager, Map<Block, RecipeHolder<EnvironmentalRecipe>> byInput) {
    }

    private static volatile Index serverIndex;

    private EnvironmentalRecipes() {
    }

    /** The single recipe for {@code input} on this server, if any (ambiguous inputs have none). Server only. */
    public static Optional<RecipeHolder<EnvironmentalRecipe>> forBlock(ServerLevel level, Block input) {
        RecipeManager manager = level.getRecipeManager();
        Index index = serverIndex;
        if (index == null || index.manager().get() != manager) {
            index = new Index(new WeakReference<>(manager), byInput(all(manager), true));
            serverIndex = index;
        }
        return Optional.ofNullable(index.byInput().get(input));
    }

    /** Effective recipes (ambiguous inputs removed), sorted by id. Not cached; for JEI and tests. */
    public static List<RecipeHolder<EnvironmentalRecipe>> effective(RecipeManager manager) {
        return byInput(all(manager), false).values().stream()
                .sorted(Comparator.comparing(holder -> holder.id().toString()))
                .toList();
    }

    /**
     * Input block → recipe. Inputs with more than one recipe are left out ({@code log}: report them as errors).
     * Package-private for tests.
     */
    static Map<Block, RecipeHolder<EnvironmentalRecipe>> byInput(Collection<RecipeHolder<EnvironmentalRecipe>> recipes,
                                                                boolean log) {
        Map<Block, List<RecipeHolder<EnvironmentalRecipe>>> grouped = recipes.stream()
                .collect(Collectors.groupingBy(holder -> holder.value().input(), LinkedHashMap::new, Collectors.toList()));
        Map<Block, RecipeHolder<EnvironmentalRecipe>> result = new LinkedHashMap<>();
        grouped.forEach((block, holders) -> {
            if (holders.size() == 1) {
                result.put(block, holders.getFirst());
            } else if (log) {
                LOGGER.error("Ambiguous environmental transformation recipes for {}: {}. All of them are disabled; "
                        + "keep exactly one recipe per input block.", block, holders.stream()
                        .map(holder -> holder.id().toString()).sorted().toList());
            }
        });
        return result;
    }

    private static List<RecipeHolder<EnvironmentalRecipe>> all(RecipeManager manager) {
        return manager.getAllRecipesFor(ModRecipes.ENVIRONMENTAL_TRANSFORMATION.get());
    }
}
