package terraformoss.gametest;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.core.Holder;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import terraformoss.Terraformoss;
import terraformoss.content.blockentity.ProcessingBlockEntity;
import terraformoss.content.item.HammerItem;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.environment.EnvironmentalTransformation;
import terraformoss.environment.EnvironmentalTransformation.Result;
import terraformoss.recipe.EnvironmentalRecipe;
import terraformoss.recipe.EnvironmentalRecipes;
import terraformoss.recipe.ProcessingKind;
import terraformoss.recipe.ProcessingRecipes;
import terraformoss.recipe.ToolCraftingRecipe;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;

/**
 * Phase 6: environmental transformation, hammer, primitive moss plate route. The random tick is tested by calling
 * the logic / the block's random-tick callback directly (no waiting for real random ticks). T20 / T21 (recipe
 * selection, MoE, crank) are the existing tests in {@link TerraformossGameTests}.
 * GameTest world = flat plains (normal / normal).
 */
@GameTestHolder(Terraformoss.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PrimitiveRouteGameTests {
    private static final String EMPTY = "empty";
    private static final String EMPTY7 = "empty7";
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    /** Centre of empty7. */
    private static final BlockPos C = new BlockPos(3, 3, 3);
    private static final BlockState LIT_CAMPFIRE = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
    private static final BlockState UNLIT_CAMPFIRE = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false);

    private PrimitiveRouteGameTests() {
    }

    // ---- Crafting (T01, T05, T10, T17, T18 + large moss ball) -----------------------------------------

    @GameTest(template = EMPTY)
    public static void primitiveCraftingRecipes(GameTestHelper helper) {
        ItemStack ball = new ItemStack(ModItems.MOSS_BALL.get());
        ItemStack large = new ItemStack(ModItems.LARGE_MOSS_BALL.get());
        assertCrafts(helper, ring(ball, ball), ModItems.LARGE_MOSS_BALL.get(), 1, "9 moss balls → large moss ball");
        assertCrafts(helper, ring(ball, new ItemStack(Items.CLAY)), ModItems.MOSSY_CLAY.get(), 1,
                "T01 8 moss balls + clay block → mossy clay");
        helper.assertTrue(craft(helper, ring(large, new ItemStack(Items.CLAY))).isEmpty(),
                "8 large moss balls + clay block: no longer a recipe");
        ItemStack e0 = ItemStack.EMPTY;
        ItemStack moss = new ItemStack(Items.MOSS_BLOCK);
        assertCrafts(helper, List.of(e0, e0, e0, e0, moss, e0, e0, e0, e0), ModItems.MOSS_BALL.get(), 1,
                "1 moss block → 1 moss ball");
        assertCrafts(helper, List.of(moss, e0, e0, e0, e0, e0, e0, e0, e0), ModItems.MOSS_BALL.get(), 1,
                "moss block → 1 moss ball (any slot)");
        helper.assertTrue(craft(helper, List.of(moss, e0, e0, e0, e0, e0, e0, e0, new ItemStack(ModItems.HAMMER.get())))
                .isEmpty(), "moss block + moss hammer: no crafting recipe (breaking it is the hammer route)");
        assertCrafts(helper, ring(ball, new ItemStack(Items.DIRT)), ModItems.MOSS_ATTACHED_DIRT.get(), 1,
                "T05 8 moss balls + dirt → moss-attached dirt");
        ItemStack s = new ItemStack(Items.STICK);
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack e = ItemStack.EMPTY;
        assertCrafts(helper, List.of(large, iron, large, e, s, e, e, s, e), ModItems.HAMMER.get(), 1,
                "T10 hammer: 2 large moss balls + iron ingot + 2 sticks");
        // T17 shapeless, any position
        ItemStack dust = new ItemStack(ModItems.MOSSY_CLAY_DUST.get());
        assertCrafts(helper, List.of(dust, iron, e, e, e, e, e, e, e), ModItems.MOSS_PLATE.get(), 1, "T17 dust + iron");
        assertCrafts(helper, List.of(e, e, iron, e, e, e, e, e, dust), ModItems.MOSS_PLATE.get(), 1, "T17 any layout");
        // T18
        assertCrafts(helper, ring(new ItemStack(ModItems.MOSS_PLATE.get()), new ItemStack(ModItems.LEAF_MOLD_DUST.get())),
                ModItems.LARGE_MOSS_PLATE.get(), 1, "T18 8 moss plates + leaf mold dust → large moss plate");
        helper.assertTrue(craft(helper, ring(new ItemStack(ModItems.MOSS_PLATE.get()), ItemStack.EMPTY)).isEmpty(),
                "8 moss plates without leaf mold dust: no recipe");
        helper.succeed();
    }

    // ---- Environmental transformation (T02-T04, T06, T22) ---------------------------------------------

    @GameTest(template = EMPTY7)
    public static void mossyClayTransformsWhenHotAndHumid(GameTestHelper helper) {
        helper.setBlock(C, ModBlocks.MOSSY_CLAY.get());
        helper.setBlock(C.offset(1, 0, 0), UNLIT_CAMPFIRE);
        helper.setBlock(C.offset(-1, 0, 0), Blocks.WATER);
        helper.assertTrue(attempt(helper, 0.0F) == Result.CONDITION_UNMET, "T03 normal / humid: temperature too low");
        helper.assertBlockPresent(ModBlocks.MOSSY_CLAY.get(), C);

        helper.setBlock(C.offset(1, 0, 0), LIT_CAMPFIRE); // plains + lit campfire + water → hot / humid
        // the real random-tick callback of the block (chance 1.0 → any roll)
        helper.getBlockState(C).randomTick(helper.getLevel(), helper.absolutePos(C), helper.getLevel().getRandom());
        helper.assertBlockPresent(ModBlocks.ALTERED_MOSSY_CLAY.get(), C);
        helper.assertTrue(itemEntities(helper).isEmpty(), "T22 no item drops when the block transforms");
        helper.assertTrue(attempt(helper, 0.0F) == Result.NO_RECIPE, "the result has no recipe of its own");
        helper.assertFalse(helper.getBlockState(C).isRandomlyTicking(), "the result does not random-tick");

        // T04: hot but without water → dry: humidity too low
        helper.setBlock(C, ModBlocks.MOSSY_CLAY.get());
        helper.setBlock(C.offset(-1, 0, 0), Blocks.AIR);
        helper.assertTrue(attempt(helper, 0.0F) == Result.CONDITION_UNMET, "T04 hot / dry: humidity too low");
        helper.assertBlockPresent(ModBlocks.MOSSY_CLAY.get(), C);
        helper.setBlock(C.offset(1, 0, 0), Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = EMPTY7)
    public static void attachedDirtBecomesLeafMoldWhenColdAndHumid(GameTestHelper helper) {
        helper.setBlock(C, ModBlocks.MOSS_ATTACHED_DIRT.get());
        helper.setBlock(C.offset(1, 0, 0), Blocks.PACKED_ICE);
        helper.assertTrue(attempt(helper, 0.0F) == Result.CONDITION_UNMET, "cold / normal: humidity too low");
        helper.setBlock(C.offset(-1, 0, 0), Blocks.WATER);
        helper.setBlock(C.offset(1, 0, 0), Blocks.ICE);
        helper.assertTrue(attempt(helper, 0.0F) == Result.CONDITION_UNMET, "ice only reaches cool");
        helper.setBlock(C.offset(1, 0, 0), Blocks.PACKED_ICE); // packed ice + water → cold / saturated
        helper.getBlockState(C).randomTick(helper.getLevel(), helper.absolutePos(C), helper.getLevel().getRandom());
        helper.assertBlockPresent(ModBlocks.LEAF_MOLD.get(), C);
        helper.assertTrue(itemEntities(helper).isEmpty(), "T22 no item drops");
        helper.setBlock(C.offset(-1, 0, 0), Blocks.AIR);
        helper.succeed();
    }

    /** A failed chance roll neither samples nor changes anything; a passing roll in the same place transforms. */
    @GameTest(template = EMPTY7)
    public static void chanceRollGatesTheTransformation(GameTestHelper helper) {
        EnvironmentalRecipe half = new EnvironmentalRecipe(ModBlocks.MOSSY_CLAY.get(), ModBlocks.ALTERED_MOSSY_CLAY.get(),
                new EnvironmentCondition(Optional.of(TemperatureLevel.HOT), Optional.empty(),
                        Optional.of(HumidityLevel.HUMID), Optional.empty()), 0.5F);
        helper.setBlock(C, ModBlocks.MOSSY_CLAY.get());
        helper.setBlock(C.offset(1, 0, 0), LIT_CAMPFIRE);
        helper.setBlock(C.offset(-1, 0, 0), Blocks.WATER);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(EnvironmentalTransformation.apply(level, helper.absolutePos(C), half, 0.5F) == Result.CHANCE_FAILED,
                "roll 0.5 with chance 0.5 fails");
        helper.assertBlockPresent(ModBlocks.MOSSY_CLAY.get(), C);
        helper.assertTrue(EnvironmentalTransformation.apply(level, helper.absolutePos(C), half, 0.49F) == Result.TRANSFORMED,
                "roll 0.49 passes");
        helper.assertBlockPresent(ModBlocks.ALTERED_MOSSY_CLAY.get(), C);
        helper.setBlock(C.offset(-1, 0, 0), Blocks.AIR);
        helper.assertTrue(EnvironmentalRecipes.effective(level.getRecipeManager()).size() == 2,
                "two effective transformation recipes (mossy clay, moss-attached dirt)");
        helper.succeed();
    }

    // ---- Leaf mold drops (T07-T09) ---------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void leafMoldDrops(GameTestHelper helper) {
        ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
        ItemStack silk = new ItemStack(Items.IRON_SHOVEL);
        silk.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (ItemStack tool : List.of(shovel, ItemStack.EMPTY)) {
            List<ItemStack> drops = drops(helper, ModBlocks.LEAF_MOLD.get(), tool);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModItems.LEAF_MOLD_DUST.get())
                    && drops.getFirst().getCount() == 1, "T07 normal break (" + tool + "): 1 leaf mold dust, got " + drops);
            helper.assertTrue(drops.stream().noneMatch(stack -> stack.is(ModItems.LEAF_MOLD.get())),
                    "T09 the block itself does not drop");
        }
        List<ItemStack> silkDrops = drops(helper, ModBlocks.LEAF_MOLD.get(), silk);
        helper.assertTrue(silkDrops.size() == 1 && silkDrops.getFirst().is(ModItems.LEAF_MOLD.get())
                && silkDrops.getFirst().getCount() == 1, "T08 silk touch: the leaf mold block only, got " + silkDrops);
        for (Block block : List.of(ModBlocks.MOSSY_CLAY.get(), ModBlocks.ALTERED_MOSSY_CLAY.get(),
                ModBlocks.MOSS_ATTACHED_DIRT.get())) {
            List<ItemStack> self = drops(helper, block, shovel);
            helper.assertTrue(self.size() == 1 && self.getFirst().is(block.asItem()), block + " drops itself");
        }
        helper.succeed();
    }

    // ---- Hammer as a crafting tool (T11-T13) -------------------------------------------------------------

    /** T11 + T12: one craft gives 1 dust, the hammer stays with 1 damage and keeps enchantments and name. */
    @GameTest(template = EMPTY)
    public static void hammerCraftUsesOneDurability(GameTestHelper helper) {
        FakePlayer player = player(helper);
        CraftingMenu menu = craftingMenu(helper, player);
        ItemStack hammer = new ItemStack(ModItems.HAMMER.get());
        hammer.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.EFFICIENCY), 2);
        hammer.set(DataComponents.CUSTOM_NAME, Component.literal("Test Hammer"));
        menu.getSlot(1).set(hammer.copy());
        menu.getSlot(5).set(new ItemStack(Items.DIRT));
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "hammer + dirt: no recipe");
        menu.getSlot(5).set(new ItemStack(ModItems.ALTERED_MOSSY_CLAY.get(), 2));
        helper.assertTrue(menu.getSlot(0).getItem().is(ModItems.MOSSY_CLAY_DUST.get())
                && menu.getSlot(0).getItem().getCount() == 1, "T11 result: 1 mossy clay dust");
        helper.assertTrue(menu.getSlot(1).getItem().getDamageValue() == 0, "showing the result costs nothing");

        menu.clicked(0, 0, ClickType.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(ModItems.MOSSY_CLAY_DUST.get()) && menu.getCarried().getCount() == 1,
                "took 1 dust");
        ItemStack after = menu.getSlot(1).getItem();
        helper.assertTrue(after.is(ModItems.HAMMER.get()) && after.getCount() == 1 && after.getDamageValue() == 1,
                "T12 the hammer stays in the grid with 1 damage, got " + after);
        helper.assertTrue(hammer.get(DataComponents.ENCHANTMENTS).equals(after.get(DataComponents.ENCHANTMENTS)) && Component.literal("Test Hammer").equals(
                after.get(DataComponents.CUSTOM_NAME)), "enchantment and custom name kept");
        helper.assertTrue(menu.getSlot(5).getItem().getCount() == 1, "one altered mossy clay used");

        // Removing the material without crafting costs nothing.
        menu.getSlot(5).set(ItemStack.EMPTY);
        helper.assertTrue(menu.getSlot(1).getItem().getDamageValue() == 1, "no craft, no durability used");
        helper.succeed();
    }

    /** T13 + shift-click: crafts until the hammer breaks, no hammer is duplicated. */
    @GameTest(template = EMPTY)
    public static void hammerBreaksDuringShiftCraft(GameTestHelper helper) {
        FakePlayer player = player(helper);
        CraftingMenu menu = craftingMenu(helper, player);
        ItemStack hammer = new ItemStack(ModItems.HAMMER.get());
        hammer.setDamageValue(hammer.getMaxDamage() - 3); // 3 crafts left
        menu.getSlot(1).set(hammer.copy()); // keep the original for the check below
        menu.getSlot(2).set(new ItemStack(ModItems.ALTERED_MOSSY_CLAY.get(), 5));
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(count(player, ModItems.MOSSY_CLAY_DUST.get()) == 3,
                "3 crafts → 3 dust, got " + count(player, ModItems.MOSSY_CLAY_DUST.get()));
        helper.assertTrue(menu.getSlot(1).getItem().isEmpty() && count(player, ModItems.HAMMER.get()) == 0
                && menu.getCarried().isEmpty(), "T13 the hammer broke and is gone");
        helper.assertTrue(menu.getSlot(2).getItem().getCount() == 2, "2 altered mossy clay left");
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty(), "no result without a hammer");
        helper.assertTrue(ToolCraftingRecipe.damaged(hammer.copyWithCount(1)).getDamageValue() == hammer.getMaxDamage() - 2,
                "damaged(): +1");
        helper.succeed();
    }

    /** The moss hammer cannot be repaired in any way: crafting grid, grindstone, anvil (material / merge), Mending. */
    @GameTest(template = EMPTY)
    public static void hammerCannotBeRepaired(GameTestHelper helper) {
        FakePlayer player = player(helper);
        ItemStack hammer = new ItemStack(ModItems.HAMMER.get());
        helper.assertFalse(hammer.isRepairable(), "not repairable");
        for (ItemStack material : List.of(new ItemStack(Items.COBBLESTONE), new ItemStack(ModItems.LARGE_MOSS_BALL.get()),
                new ItemStack(Items.IRON_INGOT))) {
            helper.assertFalse(hammer.getItem().isValidRepairItem(hammer, material), "no repair material: " + material);
        }

        CraftingMenu crafting = craftingMenu(helper, player);
        crafting.getSlot(1).set(worn());
        crafting.getSlot(2).set(worn());
        helper.assertTrue(crafting.getSlot(0).getItem().isEmpty(), "crafting grid: two worn hammers give nothing");

        GrindstoneMenu grindstone = new GrindstoneMenu(2, player.getInventory(), access(helper));
        grindstone.getSlot(0).set(worn());
        grindstone.getSlot(1).set(worn());
        helper.assertTrue(grindstone.getSlot(2).getItem().isEmpty(), "grindstone: no merge");

        AnvilMenu anvil = new AnvilMenu(3, player.getInventory(), access(helper));
        anvil.getSlot(0).set(worn());
        anvil.getSlot(1).set(worn());
        helper.assertTrue(anvil.getSlot(2).getItem().isEmpty(), "anvil: two worn hammers do not merge");
        anvil.getSlot(1).set(new ItemStack(Items.COBBLESTONE, 4));
        helper.assertTrue(anvil.getSlot(2).getItem().isEmpty(), "anvil: cobblestone does not repair");
        anvil.getSlot(1).set(book(helper, Enchantments.MENDING));
        helper.assertTrue(anvil.getSlot(2).getItem().isEmpty(), "anvil: Mending book cannot be applied");
        anvil.getSlot(1).set(book(helper, Enchantments.EFFICIENCY));
        helper.assertTrue(anvil.getSlot(2).getItem().is(ModItems.HAMMER.get()),
                "anvil works otherwise: an Efficiency book can be applied");

        Holder<Enchantment> mending = enchantment(helper, Enchantments.MENDING);
        helper.assertFalse(hammer.getItem().supportsEnchantment(hammer, mending), "Mending not supported");
        helper.assertTrue(hammer.getItem().supportsEnchantment(hammer, enchantment(helper, Enchantments.EFFICIENCY)),
                "Efficiency still supported");
        helper.succeed();
    }

    private static ItemStack worn() {
        ItemStack stack = new ItemStack(ModItems.HAMMER.get());
        stack.setDamageValue(100);
        return stack;
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(key);
    }

    private static ItemStack book(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment(helper, key), 1));
    }

    private static ContainerLevelAccess access(GameTestHelper helper) {
        return ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(POS));
    }

    // ---- Hammer as a mining tool (T14-T16) ---------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void hammerMinesLikeAStonePickaxe(GameTestHelper helper) {
        ItemStack hammer = new ItemStack(ModItems.HAMMER.get());
        ItemStack stonePickaxe = new ItemStack(Items.STONE_PICKAXE);
        helper.assertTrue(hammer.getMaxDamage() == 131 && hammer.getMaxStackSize() == 1, "durability 131, stack 1");
        for (Block block : List.of(Blocks.STONE, Blocks.COBBLESTONE, Blocks.DEEPSLATE, Blocks.IRON_ORE, Blocks.COAL_ORE,
                Blocks.GOLD_ORE, Blocks.DIAMOND_ORE, Blocks.ANCIENT_DEBRIS, Blocks.CRYING_OBSIDIAN, Blocks.DIRT,
                Blocks.OAK_LOG, ModBlocks.DENSE_MOSS_ORE.get(), ModBlocks.INDUSTRIAL_MOSS_ORE.get())) {
            BlockState state = block.defaultBlockState();
            helper.assertTrue(hammer.getDestroySpeed(state) == stonePickaxe.getDestroySpeed(state)
                            && hammer.isCorrectToolForDrops(state) == stonePickaxe.isCorrectToolForDrops(state),
                    "T14 " + block + ": same as the stone pickaxe");
        }
        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        helper.assertTrue(hammer.getDestroySpeed(obsidian) == HammerItem.FAST_BREAKING_SPEED
                && stonePickaxe.getDestroySpeed(obsidian) == 4.0F, "T15 obsidian: 50 (stone pickaxe 4)");
        helper.assertTrue(new ItemStack(Items.DIAMOND_PICKAXE).getDestroySpeed(obsidian) == 8.0F
                && new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(obsidian), "other pickaxes unchanged");
        helper.assertFalse(hammer.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "T16 diamond ore: no drop");
        helper.assertFalse(hammer.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState()), "ancient debris: no drop");
        helper.assertFalse(hammer.isCorrectToolForDrops(obsidian), "obsidian still does not drop (stone tier)");
        helper.assertTrue(hammer.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()), "iron ore drops");

        // Effective breaking progress (player, incl. the no-drop penalty): hammer faster than a diamond pickaxe
        helper.setBlock(POS, Blocks.OBSIDIAN);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        float withHammer = progress(helper, player, hammer);
        float withDiamond = progress(helper, player, new ItemStack(Items.DIAMOND_PICKAXE));
        float withStone = progress(helper, player, stonePickaxe);
        helper.assertTrue(withHammer > withDiamond && withHammer > withStone * 10,
                "obsidian progress: hammer " + withHammer + ", diamond " + withDiamond + ", stone " + withStone);
        helper.succeed();
    }

    /** Moss ore with the moss hammer: 4-8 moss balls; silk touch still gives the ore; other pickaxes stay 2-4. */
    @GameTest(template = EMPTY)
    public static void hammerCrushesMossOreForMoreMossBalls(GameTestHelper helper) {
        ItemStack hammer = new ItemStack(ModItems.HAMMER.get());
        ItemStack silkHammer = hammer.copy();
        silkHammer.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        ItemStack pickaxe = new ItemStack(Items.STONE_PICKAXE);
        for (Block ore : List.of(ModBlocks.MOSS_ORE.get(), ModBlocks.DEEPSLATE_MOSS_ORE.get())) {
            int hammerTotal = 0;
            int pickaxeTotal = 0;
            for (int i = 0; i < 50; i++) {
                List<ItemStack> withHammer = drops(helper, ore, hammer);
                helper.assertTrue(withHammer.size() == 1 && withHammer.getFirst().is(ModItems.MOSS_BALL.get())
                        && withHammer.getFirst().getCount() >= HammerItem.MOSS_ORE_MIN_DROPS
                        && withHammer.getFirst().getCount() <= HammerItem.MOSS_ORE_MAX_DROPS,
                        ore + " with the hammer: 4-8 moss balls, got " + withHammer);
                List<ItemStack> withPickaxe = drops(helper, ore, pickaxe);
                helper.assertTrue(withPickaxe.size() == 1 && withPickaxe.getFirst().getCount() >= 2
                        && withPickaxe.getFirst().getCount() <= 4, ore + " with a stone pickaxe: 2-4, got " + withPickaxe);
                hammerTotal += withHammer.getFirst().getCount();
                pickaxeTotal += withPickaxe.getFirst().getCount();
            }
            helper.assertTrue(hammerTotal > pickaxeTotal, "the hammer drops more in total");
            List<ItemStack> silk = drops(helper, ore, silkHammer);
            helper.assertTrue(silk.size() == 1 && silk.getFirst().is(ore.asItem()), "silk touch hammer: the ore itself");
        }
        helper.assertTrue(hammer.isCorrectToolForDrops(ModBlocks.MOSS_ORE.get().defaultBlockState()),
                "the hammer can harvest moss ore");
        helper.succeed();
    }

    /** Vanilla moss block broken with the moss hammer: 2-3 moss balls (global loot modifier); otherwise the block. */
    @GameTest(template = EMPTY)
    public static void hammerBreaksMossBlockIntoMossBalls(GameTestHelper helper) {
        ItemStack hammer = new ItemStack(ModItems.HAMMER.get());
        int total = 0;
        for (int i = 0; i < 50; i++) {
            List<ItemStack> drops = drops(helper, Blocks.MOSS_BLOCK, hammer);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(ModItems.MOSS_BALL.get())
                    && drops.getFirst().getCount() >= HammerItem.MOSS_BLOCK_MIN_DROPS
                    && drops.getFirst().getCount() <= HammerItem.MOSS_BLOCK_MAX_DROPS,
                    "moss block with the hammer: 2-3 moss balls, got " + drops);
            total += drops.getFirst().getCount();
        }
        helper.assertTrue(total > 100 && total < 150, "both 2 and 3 occur (50 breaks: " + total + ")");
        ItemStack silkHammer = hammer.copy();
        silkHammer.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (ItemStack tool : List.of(silkHammer, new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.IRON_HOE),
                ItemStack.EMPTY)) {
            List<ItemStack> drops = drops(helper, Blocks.MOSS_BLOCK, tool);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(Items.MOSS_BLOCK) && drops.getFirst().getCount() == 1,
                    "moss block with " + tool + ": the block itself, got " + drops);
        }
        List<ItemStack> stone = drops(helper, ModBlocks.mossStone(2).get(), hammer);
        helper.assertTrue(stone.size() == 1 && stone.getFirst().is(ModItems.mossStone(2).get()),
                "2-fold moss stone is not affected");
        helper.succeed();
    }

    // ---- Press (T19) ------------------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void pressMakesLargeMossPlateFromFourPlates(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.MOSS_PRESS.get());
        ProcessingBlockEntity press = helper.getBlockEntity(POS);
        ItemStack plates = new ItemStack(ModItems.MOSS_PLATE.get(), 5);
        helper.assertTrue(ProcessingRecipes.candidates(helper.getLevel().getRecipeManager(), ProcessingKind.PRESSING, plates)
                .size() == 1, "moss plate has one pressing recipe (selected automatically)");
        press.getInventory().setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, plates);
        helper.assertTrue(press.acceptMoe(127) == 127, "127 μMoE accepted");
        helper.assertTrue(press.getInventory().getStackInSlot(ProcessingBlockEntity.OUTPUT_SLOT).isEmpty(), "not yet");
        helper.assertTrue(press.acceptMoe(1_000) == 1, "exactly 128 μMoE");
        ItemStack output = press.getInventory().getStackInSlot(ProcessingBlockEntity.OUTPUT_SLOT);
        helper.assertTrue(output.is(ModItems.LARGE_MOSS_PLATE.get()) && output.getCount() == 1
                && press.getInventory().getStackInSlot(ProcessingBlockEntity.INPUT_SLOT).getCount() == 1,
                "T19 4 moss plates → 1 large moss plate");
        helper.assertTrue(press.acceptMoe(1_000) == 0, "1 plate left: not enough");
        helper.succeed();
    }

    // ---- Helpers ----------------------------------------------------------------------------------------

    private static Result attempt(GameTestHelper helper, float roll) {
        return EnvironmentalTransformation.tryTransform(helper.getLevel(), helper.absolutePos(C), helper.getBlockState(C),
                new FixedRandom(roll));
    }

    /** RandomSource whose nextFloat() is fixed (only nextFloat is used by the transformation). */
    private static final class FixedRandom extends net.minecraft.world.level.levelgen.LegacyRandomSource {
        private final float roll;

        FixedRandom(float roll) {
            super(0L);
            this.roll = roll;
        }

        @Override
        public float nextFloat() {
            return roll;
        }
    }

    private static List<ItemEntity> itemEntities(GameTestHelper helper) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box);
    }

    private static List<ItemStack> ring(ItemStack edge, ItemStack center) {
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            grid.add((i == 4 ? center : edge).copy());
        }
        return grid;
    }

    private static ItemStack craft(GameTestHelper helper, List<ItemStack> grid) {
        ServerLevel level = helper.getLevel();
        CraftingInput input = CraftingInput.of(3, 3, grid);
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        return recipe.map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static void assertCrafts(GameTestHelper helper, List<ItemStack> grid, ItemLike result, int count, String what) {
        ItemStack crafted = craft(helper, grid);
        helper.assertTrue(crafted.is(result.asItem()) && crafted.getCount() == count, what + ": got " + crafted);
    }

    private static List<ItemStack> drops(GameTestHelper helper, Block block, ItemStack tool) {
        helper.setBlock(POS, block);
        return Block.getDrops(helper.getBlockState(POS), helper.getLevel(), helper.absolutePos(POS), null, null, tool);
    }

    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "terraformoss_test"));
        player.getInventory().clearContent();
        return player;
    }

    /** A real crafting menu (grid slots 1-9, result 0): vanilla ResultSlot / quick-move logic is exercised. */
    private static CraftingMenu craftingMenu(GameTestHelper helper, Player player) {
        return new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(),
                helper.absolutePos(POS)));
    }

    private static int count(Player player, Item item) {
        return player.getInventory().countItem(item);
    }

    private static float progress(GameTestHelper helper, Player player, ItemStack tool) {
        player.setItemInHand(InteractionHand.MAIN_HAND, tool.copy());
        return helper.getBlockState(POS).getDestroyProgress(player, helper.getLevel(), helper.absolutePos(POS));
    }
}
