package terraformoss.datagen;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import terraformoss.Terraformoss;
import terraformoss.dev.DevContent;
import terraformoss.dev.DevProcessingRecipe;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;

/**
 * Crafting recipes. Intentionally absent (undecided specs): reverse moss-stone recipes, moss-ball compression /
 * decompression, any furnace/crafting route from ores to industrial moss balls.
 */
final class ModRecipeProvider extends RecipeProvider {
    ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        // 苔玉 x4 (2x2) -> vanilla moss block (= 1重苔石) x1
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Items.MOSS_BLOCK)
                .pattern("##")
                .pattern("##")
                .define('#', ModItems.MOSS_BALL.get())
                .unlockedBy(getHasName(ModItems.MOSS_BALL.get()), has(ModItems.MOSS_BALL.get()))
                .save(output, Terraformoss.id("moss_block_from_moss_balls"));

        // (n-1)重 x9 (3x3) -> n重 x1, for n = 2..16. 1重 = vanilla moss block. Recipe id = result id.
        for (int fold = ModBlocks.MIN_MOSS_STONE_FOLD; fold <= ModBlocks.MAX_MOSS_STONE_FOLD; fold++) {
            ItemLike lower = fold == ModBlocks.MIN_MOSS_STONE_FOLD ? Items.MOSS_BLOCK : ModItems.mossStone(fold - 1).get();
            ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, ModItems.mossStone(fold).get())
                    .pattern("###")
                    .pattern("###")
                    .pattern("###")
                    .define('#', lower)
                    .unlockedBy(getHasName(lower), has(lower))
                    .save(output, Terraformoss.id(ModBlocks.mossStoneId(fold)));
        }

        buildDevRecipes(output);
    }

    /** Development-only verification recipes. Excluded from the jar (recipe/dev/**). Not game content. */
    private static void buildDevRecipes(RecipeOutput output) {
        if (!DevContent.ENABLED) {
            return;
        }
        output.accept(Terraformoss.id(DevContent.RECIPE_PATH_PREFIX + "stone_to_cobblestone"),
                new DevProcessingRecipe(SizedIngredient.of(Items.STONE, 2), new ItemStack(Items.COBBLESTONE), 100),
                null);
    }
}
