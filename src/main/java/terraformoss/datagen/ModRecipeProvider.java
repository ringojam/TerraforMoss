package terraformoss.datagen;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import terraformoss.Terraformoss;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.recipe.ProcessingKind;
import terraformoss.recipe.ProcessingRecipe;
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

        buildMachineRecipes(output);
        buildProcessingRecipes(output);
        buildTestRecipes(output);
    }

    /** Path segment of verification-only recipes: {@code recipe/<kind>/test/}. Excluded from the jar (build.gradle). */
    static final String TEST_RECIPE_DIR = "test/";

    /**
     * Verification-only recipes for the recipe selection system (NOT game content): one material (vanilla clay
     * ball) with three pressing recipes consuming 1, 4 and 8 items. Loaded in development runs (runClient,
     * GameTests, JEI), excluded from the built jar.
     */
    private static void buildTestRecipes(RecipeOutput output) {
        test(output, "clay_ball_x1", 1, Items.BRICK, 1, 8);
        test(output, "clay_ball_x4", 4, Items.CLAY, 1, 32);
        test(output, "clay_ball_x8", 8, Items.TERRACOTTA, 2, 64);

        // Phase 5: environment conditions as levels (one material each, so none competes with another recipe)
        testEnvironment(output, "hot_kelp", Items.KELP, Items.DRIED_KELP,
                condition(TemperatureLevel.HOT, null, null, null));          // hot or higher
        testEnvironment(output, "cold_snowball", Items.SNOWBALL, Items.ICE,
                condition(null, TemperatureLevel.COLD, null, null));         // cold or lower
        testEnvironment(output, "dry_wet_sponge", Items.WET_SPONGE, Items.SPONGE,
                condition(null, null, null, HumidityLevel.DRY));             // dry or drier
        testEnvironment(output, "combined_rotten_flesh", Items.ROTTEN_FLESH, Items.LEATHER,
                condition(TemperatureLevel.WARM, TemperatureLevel.HOT, null, HumidityLevel.NORMAL)); // warm..hot, ≤ normal
    }

    private static EnvironmentCondition condition(TemperatureLevel minTemperature, TemperatureLevel maxTemperature,
                                                  HumidityLevel minHumidity, HumidityLevel maxHumidity) {
        return new EnvironmentCondition(Optional.ofNullable(minTemperature), Optional.ofNullable(maxTemperature),
                Optional.ofNullable(minHumidity), Optional.ofNullable(maxHumidity));
    }

    private static void testEnvironment(RecipeOutput output, String name, ItemLike input, ItemLike result,
                                        EnvironmentCondition condition) {
        output.accept(Terraformoss.id(ProcessingKind.PRESSING.getName() + "/" + TEST_RECIPE_DIR + name),
                new ProcessingRecipe(ProcessingKind.PRESSING, Ingredient.of(input), 1, new ItemStack(result), 8,
                        condition),
                null);
    }

    private static void test(RecipeOutput output, String name, int inputCount, ItemLike result, int resultCount,
                             long requiredMoe) {
        output.accept(Terraformoss.id(ProcessingKind.PRESSING.getName() + "/" + TEST_RECIPE_DIR + name),
                new ProcessingRecipe(ProcessingKind.PRESSING, Ingredient.of(Items.CLAY_BALL), inputCount,
                        new ItemStack(result, resultCount), requiredMoe),
                null);
    }

    /**
     * Tier 1 machines from base materials only (planks, cobblestone, sticks, moss balls / moss block), so no
     * machine needs a product of another machine (no cyclic dependency). Provisional layouts.
     */
    private static void buildMachineRecipes(RecipeOutput output) {
        // 苔プレス機: wooden frame, moss block as the pressing pad, cobblestone base
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MOSS_PRESS.get())
                .pattern("PPP")
                .pattern("SMS")
                .pattern("CCC")
                .define('P', ItemTags.PLANKS).define('S', Items.STICK).define('M', Items.MOSS_BLOCK)
                .define('C', Items.COBBLESTONE)
                .unlockedBy(getHasName(Items.MOSS_BLOCK), has(Items.MOSS_BLOCK))
                .save(output, Terraformoss.id("moss_press"));
        // 苔粉砕機: stone millstone with a stick handle, moss ball in the middle
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MOSS_GRINDER.get())
                .pattern(" S ")
                .pattern("CBC")
                .pattern("CCC")
                .define('S', Items.STICK).define('B', ModItems.MOSS_BALL.get()).define('C', Items.COBBLESTONE)
                .unlockedBy(getHasName(ModItems.MOSS_BALL.get()), has(ModItems.MOSS_BALL.get()))
                .save(output, Terraformoss.id("moss_grinder"));
        // ハンドクランク: needs pressed 2-fold plates, formed gears / rod and ground dust. All of them can be made
        // bare-handed (press / forming table buttons, grinder jumps), so there is no dependency on the crank itself.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.HAND_CRANK.get())
                .pattern("DGD")
                .pattern("PRP")
                .pattern("DGD")
                .define('P', ModItems.MOSS_PLATE_2.get()).define('G', ModItems.MOSS_GEAR.get())
                .define('R', ModItems.MOSS_ROD.get()).define('D', ModItems.MOSS_DUST.get())
                .unlockedBy(getHasName(ModItems.MOSS_PLATE_2.get()), has(ModItems.MOSS_PLATE_2.get()))
                .save(output, Terraformoss.id("hand_crank"));
        // 苔成形台: wooden workbench with tools (sticks) and moss balls
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.MOSS_FORMING_TABLE.get())
                .pattern("SBS")
                .pattern("PPP")
                .pattern("P P")
                .define('S', Items.STICK).define('B', ModItems.MOSS_BALL.get()).define('P', ItemTags.PLANKS)
                .unlockedBy(getHasName(ModItems.MOSS_BALL.get()), has(ModItems.MOSS_BALL.get()))
                .save(output, Terraformoss.id("moss_forming_table"));
    }

    /**
     * Machine recipes → data/terraformoss/recipe/<kind>/*.json. All values are provisional (not final balance);
     * the JSON is the runtime source and can be overridden by datapacks. Costs in μMoE.
     */
    private static void buildProcessingRecipes(RecipeOutput output) {
        // プレス加工
        process(output, ProcessingKind.PRESSING, "moss_plate", ModItems.MOSS_BALL.get(), 1, ModItems.MOSS_PLATE.get(), 1, 32);
        // Phase 4: 2重苔板 256 → 512 μMoE (spec: the hand crank needs 2 plates = 1,024 bare-handed clicks)
        process(output, ProcessingKind.PRESSING, "moss_plate_2", ModItems.mossStone(2).get(), 1, ModItems.MOSS_PLATE_2.get(), 1, 512);
        process(output, ProcessingKind.PRESSING, "moss_plate_3", ModItems.mossStone(3).get(), 1, ModItems.MOSS_PLATE_3.get(), 1, 2_048);
        // 粉砕加工
        process(output, ProcessingKind.GRINDING, "moss_dust", ModItems.MOSS_BALL.get(), 1, ModItems.MOSS_DUST.get(), 1, 8);
        process(output, ProcessingKind.GRINDING, "moss_dust_from_moss_block", Items.MOSS_BLOCK, 1, ModItems.MOSS_DUST.get(), 4, 32);
        // 成形加工
        process(output, ProcessingKind.FORMING, "moss_gear", ModItems.MOSS_PLATE.get(), 1, ModItems.MOSS_GEAR.get(), 1, 32);
        process(output, ProcessingKind.FORMING, "moss_rod", ModItems.MOSS_DUST.get(), 2, ModItems.MOSS_ROD.get(), 1, 32);
    }

    private static void process(RecipeOutput output, ProcessingKind kind, String name, ItemLike input, int inputCount,
                                ItemLike result, int resultCount, long requiredMoe) {
        output.accept(Terraformoss.id(kind.getName() + "/" + name),
                new ProcessingRecipe(kind, Ingredient.of(input), inputCount, new ItemStack(result, resultCount), requiredMoe),
                null);
    }
}
