package terraformoss.gametest;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import terraformoss.Terraformoss;
import terraformoss.dev.DevContent;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;

/**
 * Minimal in-game tests. Run with {@code gradlew runGameTestServer}.
 * Only enabled when the {@code neoforge.enabledGameTestNamespaces} system property includes the mod id.
 */
@GameTestHolder(Terraformoss.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TerraformossGameTests {
    /** data/terraformoss/structure/empty.nbt (3x3x3 air). */
    private static final String EMPTY = "empty";
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private TerraformossGameTests() {
    }

    @GameTest(template = EMPTY)
    public static void mossBallsCraftIntoMossBlock(GameTestHelper helper) {
        assertCrafts(helper, 2, ModItems.MOSS_BALL.get(), Items.MOSS_BLOCK);
        helper.succeed();
    }

    /** (n-1)-fold x9 → n-fold x1 for every n in 2..16 (1-fold = vanilla moss block). */
    @GameTest(template = EMPTY)
    public static void mossStonesCraftIntoNextFold(GameTestHelper helper) {
        for (int fold = ModBlocks.MIN_MOSS_STONE_FOLD; fold <= ModBlocks.MAX_MOSS_STONE_FOLD; fold++) {
            ItemLike lower = fold == ModBlocks.MIN_MOSS_STONE_FOLD ? Items.MOSS_BLOCK : ModItems.mossStone(fold - 1).get();
            assertCrafts(helper, 3, lower, ModItems.mossStone(fold).get());
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void mossStonesDropThemselves(GameTestHelper helper) {
        for (int fold = ModBlocks.MIN_MOSS_STONE_FOLD; fold <= ModBlocks.MAX_MOSS_STONE_FOLD; fold++) {
            List<ItemStack> drops = drops(helper, ModBlocks.mossStone(fold).get(), ItemStack.EMPTY);
            assertSingle(helper, drops, ModItems.mossStone(fold).get(), 1, 1);
        }
        helper.succeed();
    }

    /** Loot tables of the ores with a plain pickaxe and with silk touch. */
    @GameTest(template = EMPTY)
    public static void oreDrops(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);

        for (Block ore : List.of(ModBlocks.MOSS_ORE.get(), ModBlocks.DEEPSLATE_MOSS_ORE.get())) {
            assertSingle(helper, drops(helper, ore, pickaxe), ModItems.MOSS_BALL.get(), 2, 4);
            assertSingle(helper, drops(helper, ore, silk), ore.asItem(), 1, 1);
        }
        for (Block ore : List.of(ModBlocks.DENSE_MOSS_ORE.get(), ModBlocks.DEEPSLATE_DENSE_MOSS_ORE.get())) {
            assertSingle(helper, drops(helper, ore, pickaxe), ModItems.DENSE_MOSS_BALL.get(), 1, 2);
            assertSingle(helper, drops(helper, ore, silk), ore.asItem(), 1, 1);
        }
        for (Block ore : List.of(ModBlocks.INDUSTRIAL_MOSS_ORE.get(), ModBlocks.DEEPSLATE_INDUSTRIAL_MOSS_ORE.get(),
                ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE.get())) {
            assertSingle(helper, drops(helper, ore, pickaxe), ore.asItem(), 1, 1);
            assertSingle(helper, drops(helper, ore, silk), ore.asItem(), 1, 1);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void devProcessingRecipeIsLoaded(GameTestHelper helper) {
        if (!DevContent.ENABLED) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        helper.assertFalse(level.getRecipeManager().getAllRecipesFor(DevContent.DEV_PROCESSING_TYPE.get()).isEmpty(),
                "dev processing recipe should be loaded in development environment");
        helper.succeed();
    }

    // ---- Helpers ------------------------------------------------------------------------------------

    /** Fills a size x size grid with {@code ingredient} and asserts exactly one {@code result} is crafted. */
    private static void assertCrafts(GameTestHelper helper, int size, ItemLike ingredient, Item result) {
        ServerLevel level = helper.getLevel();
        List<ItemStack> grid = Collections.nCopies(size * size, ingredient).stream().map(ItemStack::new).toList();
        CraftingInput input = CraftingInput.of(size, size, grid);
        Optional<RecipeHolder<CraftingRecipe>> recipe =
                level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(recipe.isPresent(), "no recipe for " + size + "x" + size + " " + ingredient.asItem());
        ItemStack crafted = recipe.orElseThrow().value().assemble(input, level.registryAccess());
        helper.assertTrue(crafted.is(result) && crafted.getCount() == 1,
                size + "x" + size + " " + ingredient.asItem() + " should craft 1 " + result + ", got " + crafted);
    }

    /** Evaluates the block's loot table (GameTestHelper#destroyBlock does not drop items). */
    private static List<ItemStack> drops(GameTestHelper helper, Block block, ItemStack tool) {
        helper.setBlock(POS, block);
        return Block.getDrops(helper.getBlockState(POS), helper.getLevel(), helper.absolutePos(POS), null, null, tool);
    }

    private static void assertSingle(GameTestHelper helper, List<ItemStack> drops, Item item, int min, int max) {
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(item)
                        && drops.getFirst().getCount() >= min && drops.getFirst().getCount() <= max,
                "expected " + min + "-" + max + " " + item + ", got " + drops);
    }
}
