package terraformoss.datagen;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;
import terraformoss.Terraformoss;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.recipe.CuttingRecipe;
import terraformoss.recipe.DryingRecipe;
import terraformoss.recipe.EnvironmentalRecipe;
import terraformoss.recipe.ProcessingKind;
import terraformoss.recipe.ProcessingRecipe;
import terraformoss.recipe.ToolCraftingRecipe;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;
import terraformoss.registry.ModRecipes;
import terraformoss.registry.ModTags;

/**
 * Crafting recipes. Intentionally absent (undecided specs): reverse moss-stone recipes, moss-ball compression /
 * decompression (except the provisional 9 moss balls → 1 large moss ball and moss block → 1 moss ball of Phase 6;
 * breaking a moss block with the moss hammer gives 2-3, see ModLootModifierProvider),
 * any furnace/crafting route from ores to industrial moss balls.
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
        // Phase 6 (user request): vanilla moss block x1 → 苔玉 x1 (lossy reverse; the moss hammer gives 2-3 by breaking)
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.MOSS_BALL.get(), 1)
                .requires(Items.MOSS_BLOCK)
                .unlockedBy(getHasName(Items.MOSS_BLOCK), has(Items.MOSS_BLOCK))
                .save(output, Terraformoss.id("moss_balls_from_moss_block"));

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
        buildPrimitiveRoute(output);
        buildStations(output);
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
     * Phase 6 primitive route (all counts provisional): environmental transformation + hammer instead of machines,
     * less material-efficient than the press. Nothing here needs a moss plate, a machine casing or a machine, so
     * there is no cyclic dependency. Not yet a mandatory route (the machine recipes are unchanged).
     */
    private static void buildPrimitiveRoute(RecipeOutput output) {
        // 苔玉 x9 → 大苔玉 x1 (provisional, the start of the route; no reverse recipe)
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.LARGE_MOSS_BALL.get())
                .pattern("###").pattern("###").pattern("###")
                .define('#', ModItems.MOSS_BALL.get())
                .unlockedBy(getHasName(ModItems.MOSS_BALL.get()), has(ModItems.MOSS_BALL.get()))
                .save(output, Terraformoss.id("large_moss_ball"));
        // 苔玉 x8 around a clay block → 苔むした粘土 (user request: moss balls instead of large moss balls)
        ring(output, ModItems.MOSSY_CLAY.get(), ModItems.MOSS_BALL.get(), Items.CLAY, "mossy_clay");
        // 苔玉 x8 around dirt → 付着した土
        ring(output, ModItems.MOSS_ATTACHED_DIRT.get(), ModItems.MOSS_BALL.get(), Items.DIRT, "moss_attached_dirt");
        // ハンマー (moss hammer): 2 large moss balls bound by an iron ingot, 2 sticks as the handle (user request)
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.HAMMER.get())
                .pattern("MIM").pattern(" S ").pattern(" S ")
                .define('M', ModItems.LARGE_MOSS_BALL.get()).define('I', Tags.Items.INGOTS_IRON)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(ModItems.LARGE_MOSS_BALL.get()), has(ModItems.LARGE_MOSS_BALL.get()))
                .save(output, Terraformoss.id("hammer"));
        // 変質した苔むした粘土 + ハンマー → 苔粘土粉末 x1 (the hammer loses 1 durability, ToolCraftingRecipe)
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.MOSSY_CLAY_DUST.get(), 1)
                .requires(ModItems.ALTERED_MOSSY_CLAY.get()).requires(ModItems.HAMMER.get())
                .unlockedBy(getHasName(ModItems.ALTERED_MOSSY_CLAY.get()), has(ModItems.ALTERED_MOSSY_CLAY.get()))
                .save(toolCrafting(output), Terraformoss.id("mossy_clay_dust"));
        // 苔粘土粉末 + 鉄インゴット → 苔板 (shapeless; the press recipe moss ball → plate stays)
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.MOSS_PLATE.get())
                .requires(ModItems.MOSSY_CLAY_DUST.get()).requires(Tags.Items.INGOTS_IRON)
                .unlockedBy(getHasName(ModItems.MOSSY_CLAY_DUST.get()), has(ModItems.MOSSY_CLAY_DUST.get()))
                .save(output, Terraformoss.id("moss_plate_from_mossy_clay_dust"));
        // 苔板 x8 around 腐葉土の粉 → 大苔板 (the press needs only 4 plates and no dust)
        ring(output, ModItems.LARGE_MOSS_PLATE.get(), ModItems.MOSS_PLATE.get(), ModItems.LEAF_MOLD_DUST.get(),
                "large_moss_plate");

        // Environmental transformations (conditions and chances provisional; JSON can be changed by datapacks)
        transformation(output, ModBlocks.MOSSY_CLAY.get(), ModBlocks.ALTERED_MOSSY_CLAY.get(),
                condition(TemperatureLevel.HOT, null, HumidityLevel.HUMID, null), 1.0F);   // hot+, humid+
        transformation(output, ModBlocks.MOSS_ATTACHED_DIRT.get(), ModBlocks.LEAF_MOLD.get(),
                condition(null, TemperatureLevel.COLD, HumidityLevel.HUMID, null), 1.0F);  // cold-, humid+
    }

    /**
     * Phase 7 primitive stations, knife and their provisional recipes. None needs a machine casing or a moss plate.
     * The cutting board uses dried planks (user request) so that it does not collide with the vanilla slab recipe.
     */
    private static void buildStations(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.DRYING_RACK.get())
                .pattern("SSS").pattern("T T").pattern("P P")
                .define('S', Items.STICK).define('T', Items.STRING).define('P', ItemTags.PLANKS)
                .unlockedBy(getHasName(Items.STRING), has(Items.STRING))
                .save(output, Terraformoss.id("drying_rack"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.CUTTING_BOARD.get())
                .pattern("PPP")
                .define('P', ModItems.DRIED_PLANKS.get())
                .unlockedBy(getHasName(ModItems.DRIED_PLANKS.get()), has(ModItems.DRIED_PLANKS.get()))
                .save(output, Terraformoss.id("cutting_board"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, ModItems.KNIFE.get())
                .requires(Items.FLINT).requires(Items.STICK)
                .unlockedBy(getHasName(Items.FLINT), has(Items.FLINT))
                .save(output, Terraformoss.id("knife"));

        EnvironmentCondition hotAndDry = condition(TemperatureLevel.HOT, null, null, HumidityLevel.DRY);
        drying(output, "dried_moss_fiber", Ingredient.of(ModItems.MOSS_FIBER.get()),
                new ItemStack(ModItems.DRIED_MOSS_FIBER.get()), hotAndDry, 1.0F);
        drying(output, "dried_planks", Ingredient.of(ItemTags.PLANKS),
                new ItemStack(ModItems.DRIED_PLANKS.get()), hotAndDry, 1.0F);
        output.accept(Terraformoss.id(ModRecipes.CUTTING_NAME + "/moss_fiber"),
                new CuttingRecipe(Ingredient.of(ModItems.MOSS_BALL.get()), Ingredient.of(ModTags.Items.KNIVES),
                        new ItemStack(ModItems.MOSS_FIBER.get(), 2), 1), null);
    }

    private static void drying(RecipeOutput output, String name, Ingredient input, ItemStack result,
                               EnvironmentCondition condition, float chance) {
        output.accept(Terraformoss.id(ModRecipes.DRYING_NAME + "/" + name),
                new DryingRecipe(input, result, condition, chance), null);
    }

    /** 3x3: {@code edge} x8 around {@code center}. Recipe id = {@code name}. */
    private static void ring(RecipeOutput output, ItemLike result, ItemLike edge, ItemLike center, String name) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result)
                .pattern("EEE").pattern("ECE").pattern("EEE")
                .define('E', edge).define('C', center)
                .unlockedBy(getHasName(edge), has(edge))
                .save(output, Terraformoss.id(name));
    }

    /** {@code recipe/environmental_transformation/<input path>}. */
    private static void transformation(RecipeOutput output, Block input, Block result, EnvironmentCondition condition,
                                       float chance) {
        output.accept(Terraformoss.id(ModRecipes.ENVIRONMENTAL_TRANSFORMATION_NAME + "/"
                        + BuiltInRegistries.BLOCK.getKey(input).getPath()),
                new EnvironmentalRecipe(input, result, condition, chance), null);
    }

    /** Saves vanilla shapeless recipes as {@link ToolCraftingRecipe} (same JSON, type crafting_shapeless_tool). */
    private static RecipeOutput toolCrafting(RecipeOutput output) {
        return new RecipeOutput() {
            @Override
            public Advancement.Builder advancement() {
                return output.advancement();
            }

            @Override
            public void accept(ResourceLocation id, Recipe<?> recipe, @Nullable AdvancementHolder advancement,
                               ICondition... conditions) {
                output.accept(id, new ToolCraftingRecipe((ShapelessRecipe) recipe), advancement, conditions);
            }
        };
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
        // Phase 6: 苔板 x4 → 大苔板 (crafting needs 8 plates + leaf mold dust)
        process(output, ProcessingKind.PRESSING, "large_moss_plate", ModItems.MOSS_PLATE.get(), 4, ModItems.LARGE_MOSS_PLATE.get(), 1, 128);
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
