package terraformoss.gametest;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.items.ItemStackHandler;
import terraformoss.Terraformoss;
import terraformoss.api.energy.MoeReceiver;
import terraformoss.content.block.GrinderBlock;
import terraformoss.content.block.HandCrankBlock;
import terraformoss.content.blockentity.ProcessingBlockEntity;
import terraformoss.core.environment.EnvironmentCalculator.EnvironmentBreakdown;
import terraformoss.core.environment.EnvironmentSnapshot;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.environment.EnvironmentCache;
import terraformoss.environment.EnvironmentSampler;
import terraformoss.menu.ProcessingMenu;
import terraformoss.network.ModNetwork;
import terraformoss.network.SelectRecipePayload;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;
import terraformoss.registry.ModMenus;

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

    /** Moss press logic on the real block entity (GUI-free parts of the manual checks). Values in μMoE. */
    @GameTest(template = EMPTY)
    public static void pressProcessesOnlyValidInputWithMoe(GameTestHelper helper) {
        ProcessingBlockEntity press = place(helper, ModBlocks.MOSS_PRESS.get());
        ItemStackHandler inventory = press.getInventory();

        helper.assertTrue(press.acceptMoe(1) == 0, "no input: no MoE accepted");
        inventory.setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, new ItemStack(Items.DIRT));
        helper.assertTrue(press.acceptMoe(1) == 0, "invalid input: no MoE accepted");

        inventory.setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, new ItemStack(ModItems.MOSS_BALL.get(), 2));
        helper.assertTrue(press.acceptMoe(0) == 0 && press.acceptMoe(-5) == 0, "non-positive MoE rejected");
        for (int i = 0; i < 31; i++) {
            helper.assertTrue(press.acceptMoe(1) == 1, "click " + i + " should add 1 μMoE");
        }
        helper.assertTrue(press.getProgress() == 31 && output(press).isEmpty() && input(press).getCount() == 2,
                "nothing consumed or produced before 32 μMoE");
        helper.assertTrue(press.acceptMoe(5) == 1, "only the missing 1 μMoE is accepted");
        helper.assertTrue(output(press).is(ModItems.MOSS_PLATE.get()) && output(press).getCount() == 1
                && input(press).getCount() == 1 && press.getProgress() == 0, "32 μMoE: 1 moss ball -> 1 moss plate");

        // Changing the input item mid-way resets progress (removing the input never pays out).
        press.acceptMoe(10);
        inventory.setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, ItemStack.EMPTY);
        inventory.setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, new ItemStack(ModItems.MOSS_BALL.get()));
        helper.assertTrue(press.getProgress() == 0, "progress reset after the input was removed");

        // Taking finished products out does not reset progress.
        press.acceptMoe(10);
        inventory.extractItem(ProcessingBlockEntity.OUTPUT_SLOT, 1, false);
        helper.assertTrue(press.getProgress() == 10, "taking the output keeps progress");

        // Output full: no MoE accepted, nothing consumed.
        inventory.setStackInSlot(ProcessingBlockEntity.OUTPUT_SLOT, new ItemStack(ModItems.MOSS_PLATE.get(), 64));
        helper.assertTrue(press.acceptMoe(100) == 0 && input(press).getCount() == 1
                && output(press).getCount() == 64, "output full: input kept, no MoE accepted");
        helper.succeed();
    }

    /** Each machine runs only its own recipe type: the same input gives different results (T03-T06). */
    @GameTest(template = EMPTY)
    public static void machinesRunOnlyTheirOwnRecipeType(GameTestHelper helper) {
        // moss ball: press -> moss plate (32), grinder -> moss dust (8), forming table -> no recipe
        assertProcess(helper, ModBlocks.MOSS_PRESS.get(), new ItemStack(ModItems.MOSS_BALL.get()), 32,
                new ItemStack(ModItems.MOSS_PLATE.get()));
        assertProcess(helper, ModBlocks.MOSS_GRINDER.get(), new ItemStack(ModItems.MOSS_BALL.get()), 8,
                new ItemStack(ModItems.MOSS_DUST.get()));
        assertProcess(helper, ModBlocks.MOSS_FORMING_TABLE.get(), new ItemStack(ModItems.MOSS_BALL.get()), 0, null);
        // moss block: grinder -> 4 dust (32); multi-fold stones -> plates
        assertProcess(helper, ModBlocks.MOSS_GRINDER.get(), new ItemStack(Items.MOSS_BLOCK), 32,
                new ItemStack(ModItems.MOSS_DUST.get(), 4));
        assertProcess(helper, ModBlocks.MOSS_PRESS.get(), new ItemStack(ModItems.mossStone(2).get()), 512,
                new ItemStack(ModItems.MOSS_PLATE_2.get()));
        assertProcess(helper, ModBlocks.MOSS_PRESS.get(), new ItemStack(ModItems.mossStone(3).get()), 2_048,
                new ItemStack(ModItems.MOSS_PLATE_3.get()));
        // forming: plate -> gear (32), 2 dust -> rod (32); 1 dust is not enough; a plate cannot be ground
        assertProcess(helper, ModBlocks.MOSS_FORMING_TABLE.get(), new ItemStack(ModItems.MOSS_PLATE.get()), 32,
                new ItemStack(ModItems.MOSS_GEAR.get()));
        assertProcess(helper, ModBlocks.MOSS_FORMING_TABLE.get(), new ItemStack(ModItems.MOSS_DUST.get(), 2), 32,
                new ItemStack(ModItems.MOSS_ROD.get()));
        assertProcess(helper, ModBlocks.MOSS_FORMING_TABLE.get(), new ItemStack(ModItems.MOSS_DUST.get(), 1), 0, null);
        assertProcess(helper, ModBlocks.MOSS_GRINDER.get(), new ItemStack(ModItems.MOSS_PLATE.get()), 0, null);
        helper.succeed();
    }

    /** Save/load (incl. the Phase 2 "work" key = WU, read 1:1 as μMoE) and dropping the contents once. */
    @GameTest(template = EMPTY)
    public static void machineSavesStateAndDropsContents(GameTestHelper helper) {
        ProcessingBlockEntity press = place(helper, ModBlocks.MOSS_PRESS.get());
        press.getInventory().setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, new ItemStack(ModItems.MOSS_BALL.get(), 3));
        press.getInventory().setStackInSlot(ProcessingBlockEntity.OUTPUT_SLOT, new ItemStack(ModItems.MOSS_PLATE.get(), 5));
        press.acceptMoe(12);

        CompoundTag tag = press.saveWithFullMetadata(helper.getLevel().registryAccess());
        helper.assertTrue(tag.getLong("moe") == 12 && !tag.contains("work") && tag.contains("selected"),
                "saved as μMoE under \"moe\" with the selected recipe");
        ProcessingBlockEntity copy = reload(helper, press, tag);
        helper.assertTrue(copy.getProgress() == 12 && input(copy).getCount() == 3 && output(copy).getCount() == 5,
                "progress and items restored");
        helper.assertTrue(copy.acceptMoe(20) == 20 && output(copy).getCount() == 6, "restored progress continues");

        CompoundTag legacy = tag.copy();
        legacy.remove("moe");
        legacy.remove("selected");
        legacy.putString("recipe", Terraformoss.id("pressing/moss_plate").toString()); // Phase 2/3 key
        legacy.putLong("work", 12); // Phase 2 save (WU)
        ProcessingBlockEntity legacyCopy = reload(helper, press, legacy);
        helper.assertTrue(legacyCopy.getProgress() == 12
                && Terraformoss.id("pressing/moss_plate").equals(legacyCopy.getSelectedRecipeId()),
                "legacy save: 12 WU loads as 12 μMoE, its recipe becomes the selection");

        // The detached copies above do not affect the placed press: it still holds 3 balls and 5 plates.
        // assertItemEntityCountIs sums stack sizes, so exactly 3 / 5 proves the contents dropped once.
        helper.destroyBlock(POS);
        helper.assertItemEntityCountIs(ModItems.MOSS_BALL.get(), POS, 2.0, 3);
        helper.assertItemEntityCountIs(ModItems.MOSS_PLATE.get(), POS, 2.0, 5);
        helper.succeed();
    }

    /** GUI work button: 1 μMoE per press on button machines; rejected by the jump-driven grinder. */
    @GameTest(template = EMPTY)
    public static void workButtonAddsMoeExceptOnGrinder(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ProcessingBlockEntity press = place(helper, ModBlocks.MOSS_PRESS.get());
        press.getInventory().setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, new ItemStack(ModItems.MOSS_BALL.get()));
        ProcessingMenu menu = new ProcessingMenu(ModMenus.MOSS_PRESS.get(), 1, player.getInventory(), press);
        helper.assertTrue(menu.clickMenuButton(player, ProcessingMenu.BUTTON_WORK), "work button handled");
        helper.assertTrue(press.getProgress() == ProcessingBlockEntity.MANUAL_MOE_PER_ACTION, "one press = 1 μMoE");
        helper.assertFalse(menu.clickMenuButton(player, 99), "unknown button ignored");

        ProcessingBlockEntity grinder = place(helper, ModBlocks.MOSS_GRINDER.get());
        grinder.getInventory().setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, new ItemStack(ModItems.MOSS_BALL.get()));
        ProcessingMenu grinderMenu = new ProcessingMenu(ModMenus.MOSS_GRINDER.get(), 2, player.getInventory(), grinder);
        helper.assertFalse(grinderMenu.clickMenuButton(player, ProcessingMenu.BUTTON_WORK), "grinder has no button");
        helper.assertTrue(grinder.getProgress() == 0, "grinder button adds nothing");
        helper.succeed();
    }

    /**
     * Grinder landings (Block#fallOn is what vanilla calls once per landing): a jump adds 4 μMoE; small drops,
     * non-players and the height fallen from do not change that. Real jumping is a manual check.
     */
    @GameTest(template = EMPTY)
    public static void grinderAcceptsMoeOnlyFromPlayerJumps(GameTestHelper helper) {
        ProcessingBlockEntity grinder = place(helper, ModBlocks.MOSS_GRINDER.get());
        GrinderBlock block = ModBlocks.MOSS_GRINDER.get();
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(POS);
        BlockState state = helper.getBlockState(POS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        block.fallOn(level, state, pos, player, 1.25F);
        helper.assertTrue(grinder.getProgress() == 0, "no input: nothing accepted");

        grinder.getInventory().setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, new ItemStack(ModItems.MOSS_BALL.get(), 2));
        block.fallOn(level, state, pos, player, 1.25F);
        helper.assertTrue(grinder.getProgress() == GrinderBlock.MOE_PER_JUMP, "normal jump (1.25) adds 4 μMoE");
        block.fallOn(level, state, pos, player, 0.5F);
        block.fallOn(level, state, pos, player, 0.25F);
        helper.assertTrue(grinder.getProgress() == 4, "steps / hopping onto it (< 1.0) add nothing");
        // 2nd valid landing, from high up: still only 4 μMoE → 8 μMoE reached: 1 moss ball -> 1 moss dust.
        block.fallOn(level, state, pos, player, 20F);
        helper.assertTrue(grinder.getProgress() == 0 && output(grinder).getCount() == 1
                && output(grinder).is(ModItems.MOSS_DUST.get()) && input(grinder).getCount() == 1,
                "two jumps (4 + 4 μMoE, fall height ignored) grind 1 moss ball into 1 moss dust");

        ItemEntity item = helper.spawnItem(Items.STONE, 1.5F, 2.5F, 1.5F);
        block.fallOn(level, state, pos, item, 5F);
        helper.assertTrue(grinder.getProgress() == 0, "item entities add nothing");

        block.fallOn(level, state, pos, player, 1.25F);
        helper.assertTrue(grinder.getProgress() == GrinderBlock.MOE_PER_JUMP, "next jump starts the next operation");
        helper.succeed();
    }

    /** The three machines (base materials) and the hand crank (Phase 4 T01) have crafting recipes. */
    @GameTest(template = EMPTY)
    public static void machinesHaveCraftingRecipes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var craftable = new java.util.ArrayList<>(ModItems.MACHINE_ITEMS);
        craftable.add(ModItems.HAND_CRANK);
        for (var machine : craftable) {
            var recipe = level.getRecipeManager().byKey(machine.getId());
            helper.assertTrue(recipe.isPresent() && recipe.get().value().getType() == RecipeType.CRAFTING
                            && recipe.get().value().getResultItem(level.registryAccess()).is(machine.get()),
                    "crafting recipe for " + machine.getId());
        }
        helper.succeed();
    }

    // ---- Recipe selection (verification recipes: clay ball x1 / x4 / x8 in pressing/test/) ---------

    private static final ResourceLocation CLAY_X1 = Terraformoss.id("pressing/test/clay_ball_x1");
    private static final ResourceLocation CLAY_X4 = Terraformoss.id("pressing/test/clay_ball_x4");
    private static final ResourceLocation CLAY_X8 = Terraformoss.id("pressing/test/clay_ball_x8");

    /** 64 items: nothing runs until a recipe is chosen; x1 runs repeatedly; x4 can be chosen on the same input. */
    @GameTest(template = EMPTY)
    public static void selectedRecipeRunsRepeatedly(GameTestHelper helper) {
        ProcessingBlockEntity press = place(helper, ModBlocks.MOSS_PRESS.get());
        setInput(press, new ItemStack(Items.CLAY_BALL, 64));
        helper.assertTrue(press.candidates().size() == 3, "x1 / x4 / x8 are candidates, got " + press.candidates());
        helper.assertTrue(press.acceptMoe(100) == 0 && press.getSelectedRecipeId() == null,
                "several candidates: no automatic choice (largest count is NOT preferred)");

        helper.assertTrue(press.selectRecipe(CLAY_X1), "select x1");
        for (int i = 0; i < 3; i++) {
            helper.assertTrue(press.acceptMoe(8) == 8, "x1 operation " + i);
        }
        helper.assertTrue(output(press).is(Items.BRICK) && output(press).getCount() == 3
                && input(press).getCount() == 61 && CLAY_X1.equals(press.getSelectedRecipeId()),
                "x1 ran 3 times in a row and stays selected");

        setOutput(press, ItemStack.EMPTY);
        helper.assertTrue(press.selectRecipe(CLAY_X4), "select x4 on the same input");
        helper.assertTrue(press.acceptMoe(32) == 32 && output(press).is(Items.CLAY) && input(press).getCount() == 57,
                "x4 consumed 4 items");
        helper.succeed();
    }

    /** Too few items: waits (no switch to a smaller recipe); adding items does not switch to a larger one. */
    @GameTest(template = EMPTY)
    public static void stackSizeNeverChangesTheSelectedRecipe(GameTestHelper helper) {
        ProcessingBlockEntity press = place(helper, ModBlocks.MOSS_PRESS.get());
        setInput(press, new ItemStack(Items.CLAY_BALL, 5));
        helper.assertTrue(press.selectRecipe(CLAY_X8), "x8 can be selected with only 5 items");
        helper.assertTrue(press.acceptMoe(64) == 0 && output(press).isEmpty() && input(press).getCount() == 5
                && CLAY_X8.equals(press.getSelectedRecipeId()), "5 items: x8 waits, no switch to x1 / x4");
        setInput(press, new ItemStack(Items.CLAY_BALL, 8));
        helper.assertTrue(press.acceptMoe(64) == 64 && output(press).is(Items.TERRACOTTA)
                && output(press).getCount() == 2 && input(press).isEmpty(), "after adding items x8 runs");

        setOutput(press, ItemStack.EMPTY);
        setInput(press, new ItemStack(Items.CLAY_BALL, 3));
        press.selectRecipe(CLAY_X1);
        setInput(press, new ItemStack(Items.CLAY_BALL, 64));
        helper.assertTrue(press.acceptMoe(8) == 8 && output(press).is(Items.BRICK)
                && CLAY_X1.equals(press.getSelectedRecipeId()), "adding items keeps x1");
        helper.succeed();
    }

    /** Changing the recipe mid-way resets the progress and consumes nothing. */
    @GameTest(template = EMPTY)
    public static void changingRecipeResetsProgress(GameTestHelper helper) {
        ProcessingBlockEntity press = place(helper, ModBlocks.MOSS_PRESS.get());
        setInput(press, new ItemStack(Items.CLAY_BALL, 16));
        press.selectRecipe(CLAY_X4);
        press.acceptMoe(30);
        helper.assertTrue(press.getProgress() == 30, "30 / 32 on x4");
        helper.assertTrue(press.selectRecipe(CLAY_X8) && press.getProgress() == 0 && input(press).getCount() == 16
                && output(press).isEmpty(), "switching to x8: progress 0, nothing consumed");
        helper.assertTrue(press.acceptMoe(2) == 2 && output(press).isEmpty(), "x4's 30 μMoE was not carried over");
        press.selectRecipe(CLAY_X8); // re-selecting the same recipe keeps the progress
        helper.assertTrue(press.getProgress() == 2, "re-selecting the current recipe keeps progress");
        helper.succeed();
    }

    /** Selection survives completion, a full output, an empty input and reloads; a different material clears it. */
    @GameTest(template = EMPTY)
    public static void selectionLifecycle(GameTestHelper helper) {
        ProcessingBlockEntity press = place(helper, ModBlocks.MOSS_PRESS.get());
        setInput(press, new ItemStack(Items.CLAY_BALL, 16));
        press.selectRecipe(CLAY_X4);

        setOutput(press, new ItemStack(Items.CLAY, 64));
        helper.assertTrue(press.acceptMoe(32) == 0 && CLAY_X4.equals(press.getSelectedRecipeId()),
                "output full: waits, selection kept");
        setOutput(press, ItemStack.EMPTY);

        setInput(press, ItemStack.EMPTY);
        press.acceptMoe(1);
        setInput(press, new ItemStack(Items.CLAY_BALL, 4));
        helper.assertTrue(CLAY_X4.equals(press.getSelectedRecipeId()), "temporarily empty input: selection kept");

        press.acceptMoe(12);
        CompoundTag tag = press.saveWithFullMetadata(helper.getLevel().registryAccess());
        ProcessingBlockEntity copy = reload(helper, press, tag);
        helper.assertTrue(CLAY_X4.equals(copy.getSelectedRecipeId()) && copy.getProgress() == 12,
                "reload: selection and progress restored");

        setInput(press, new ItemStack(Items.DIRT));
        helper.assertTrue(press.getSelectedRecipeId() == null && press.getProgress() == 0,
                "different material without recipes: selection cleared");
        setInput(press, new ItemStack(ModItems.MOSS_BALL.get()));
        helper.assertTrue(Terraformoss.id("pressing/moss_plate").equals(press.getSelectedRecipeId()),
                "a single candidate is selected automatically");
        helper.succeed();
    }

    /** Server-side validation of selection requests (machine kind, recipe id, material, open menu). */
    @GameTest(template = EMPTY)
    public static void selectionRequestsAreValidated(GameTestHelper helper) {
        ProcessingBlockEntity press = place(helper, ModBlocks.MOSS_PRESS.get());
        setInput(press, new ItemStack(Items.CLAY_BALL, 4));
        helper.assertFalse(press.selectRecipe(Terraformoss.id("grinding/moss_dust")), "recipe of another kind");
        helper.assertFalse(press.selectRecipe(Terraformoss.id("pressing/moss_plate")), "recipe for another material");
        helper.assertFalse(press.selectRecipe(Terraformoss.id("pressing/no_such_recipe")), "unknown recipe");
        helper.assertTrue(press.getSelectedRecipeId() == null, "nothing selected by invalid requests");

        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel()); // shared: restored below
        Vec3 center = helper.absoluteVec(Vec3.atCenterOf(POS));
        player.moveTo(center.x, center.y + 1, center.z);
        ProcessingMenu menu = new ProcessingMenu(ModMenus.MOSS_PRESS.get(), 7, player.getInventory(), press);
        player.containerMenu = menu;
        try {
            helper.assertFalse(ModNetwork.handleSelectRecipe(player, new SelectRecipePayload(8, CLAY_X4)),
                    "request for a menu that is not open");
            helper.assertTrue(ModNetwork.handleSelectRecipe(player, new SelectRecipePayload(7, CLAY_X4))
                    && CLAY_X4.equals(press.getSelectedRecipeId()), "valid request applied");
        } finally {
            player.containerMenu = player.inventoryMenu;
        }
        helper.succeed();
    }

    private static void setInput(ProcessingBlockEntity machine, ItemStack stack) {
        machine.getInventory().setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, stack);
    }

    private static void setOutput(ProcessingBlockEntity machine, ItemStack stack) {
        machine.getInventory().setStackInSlot(ProcessingBlockEntity.OUTPUT_SLOT, stack);
    }

    // ---- Hand crank (machine at POS, crank on top of it facing DOWN) ----------------------------------

    private static final BlockPos CRANK = POS.above();

    private static BlockState crank(Direction facing) {
        return ModBlocks.HAND_CRANK.get().defaultBlockState().setValue(HandCrankBlock.FACING, facing);
    }

    private static int crankAngle(GameTestHelper helper) {
        return helper.getBlockState(CRANK).getValue(HandCrankBlock.ANGLE);
    }

    /** One turn by {@code player} on the crank at CRANK. */
    private static long turn(GameTestHelper helper, Player player) {
        return HandCrankBlock.turn(helper.getLevel(), helper.absolutePos(CRANK), helper.getBlockState(CRANK), player);
    }

    /** Places {@code machine} with {@code input} at POS and a crank on top; returns the machine. */
    private static ProcessingBlockEntity cranked(GameTestHelper helper, Block machine, ItemStack input) {
        helper.setBlock(CRANK, Blocks.AIR);
        ProcessingBlockEntity be = place(helper, machine);
        setInput(be, input);
        helper.setBlock(CRANK, crank(Direction.DOWN));
        return be;
    }

    /** T02 / T14: attaches only to a machine (never to another crank) and pops off when the machine goes. */
    @GameTest(template = EMPTY)
    public static void crankAttachesOnlyToMachines(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        cranked(helper, ModBlocks.MOSS_PRESS.get(), ItemStack.EMPTY);
        helper.assertBlockPresent(ModBlocks.HAND_CRANK.get(), CRANK);
        helper.assertTrue(crank(Direction.DOWN).canSurvive(level, helper.absolutePos(CRANK)), "attached to the press");
        helper.assertFalse(crank(Direction.UP).canSurvive(level, helper.absolutePos(CRANK)), "nothing above: no support");
        BlockPos onTop = helper.absolutePos(CRANK.above());
        helper.assertFalse(crank(Direction.DOWN).canSurvive(level, onTop), "a crank cannot attach to another crank");
        helper.assertTrue(MoeReceiver.attachedTo(level, onTop, Direction.DOWN).isEmpty(), "a crank is not a receiver");

        helper.setBlock(POS, Blocks.AIR);
        helper.assertBlockNotPresent(ModBlocks.HAND_CRANK.get(), CRANK);
        helper.assertItemEntityPresent(ModItems.HAND_CRANK.get(), CRANK, 2.0);
        helper.succeed();
    }

    /** T03-T07: drives press, grinder and forming table; at most 128 μMoE per turn; food is used. */
    @GameTest(template = EMPTY)
    public static void crankDrivesAllMachines(GameTestHelper helper) {
        record Case(Block machine, ItemStack input, ItemStack output, long cost) {
        }
        for (Case c : java.util.List.of(
                new Case(ModBlocks.MOSS_PRESS.get(), new ItemStack(ModItems.MOSS_BALL.get()), new ItemStack(ModItems.MOSS_PLATE.get()), 32),
                new Case(ModBlocks.MOSS_GRINDER.get(), new ItemStack(Items.MOSS_BLOCK), new ItemStack(ModItems.MOSS_DUST.get(), 4), 32),
                new Case(ModBlocks.MOSS_FORMING_TABLE.get(), new ItemStack(ModItems.MOSS_PLATE.get()), new ItemStack(ModItems.MOSS_GEAR.get()), 32))) {
            ProcessingBlockEntity machine = cranked(helper, c.machine(), c.input());
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertTrue(turn(helper, player) == c.cost() && ItemStack.matches(output(machine), c.output()),
                    c.machine().getName().getString() + ": one turn completes a " + c.cost() + " μMoE recipe");
            helper.assertTrue(player.getFoodData().getExhaustionLevel() == HandCrankBlock.EXHAUSTION_PER_TURN,
                    "exhaustion " + HandCrankBlock.EXHAUSTION_PER_TURN + " per successful turn");
            helper.assertTrue(crankAngle(helper) == 1, "a successful turn moves the handle a quarter");
        }
        ProcessingBlockEntity press = cranked(helper, ModBlocks.MOSS_PRESS.get(), new ItemStack(ModItems.mossStone(2).get()));
        helper.assertTrue(turn(helper, helper.makeMockPlayer(GameType.SURVIVAL)) == HandCrankBlock.MOE_PER_TURN
                && press.getProgress() == 128 && output(press).isEmpty(), "512 μMoE recipe: 128 per turn, not done yet");
        helper.succeed();
    }

    /** T08-T10: no MoE and no food when nothing can be processed, when hungry; creative uses no food. */
    @GameTest(template = EMPTY)
    public static void crankUsesFoodOnlyWhenProcessing(GameTestHelper helper) {
        record Case(String what, Block machine, ItemStack input, @Nullable ItemStack output) {
        }
        for (Case c : java.util.List.of(
                new Case("no input", ModBlocks.MOSS_PRESS.get(), ItemStack.EMPTY, null),
                new Case("not enough material", ModBlocks.MOSS_FORMING_TABLE.get(), new ItemStack(ModItems.MOSS_DUST.get()), null),
                new Case("no recipe selected", ModBlocks.MOSS_PRESS.get(), new ItemStack(Items.CLAY_BALL, 64), null),
                new Case("output full", ModBlocks.MOSS_PRESS.get(), new ItemStack(ModItems.MOSS_BALL.get()),
                        new ItemStack(ModItems.MOSS_PLATE.get(), 64)))) {
            ProcessingBlockEntity machine = cranked(helper, c.machine(), c.input());
            if (c.output() != null) {
                setOutput(machine, c.output());
            }
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertTrue(turn(helper, player) == 0 && player.getFoodData().getExhaustionLevel() == 0
                    && ItemStack.matches(input(machine), c.input()) && crankAngle(helper) == 0,
                    c.what() + ": no MoE, no food, input kept, handle does not move");
        }

        ProcessingBlockEntity press = cranked(helper, ModBlocks.MOSS_PRESS.get(), new ItemStack(ModItems.MOSS_BALL.get()));
        Player hungry = helper.makeMockPlayer(GameType.SURVIVAL);
        hungry.getFoodData().setFoodLevel(HandCrankBlock.MIN_FOOD_LEVEL - 1);
        helper.assertTrue(turn(helper, hungry) == 0 && press.getProgress() == 0 && output(press).isEmpty(),
                "food level " + (HandCrankBlock.MIN_FOOD_LEVEL - 1) + ": the crank does not turn");

        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.getFoodData().setFoodLevel(0);
        helper.assertTrue(turn(helper, creative) == 32 && creative.getFoodData().getExhaustionLevel() == 0,
                "creative: works without food and uses none");
        helper.succeed();
    }

    /** T11 + cooldown: the selected recipe is kept; a player can turn once per COOLDOWN_TICKS. */
    @GameTest(template = EMPTY)
    public static void crankKeepsSelectionAndCooldown(GameTestHelper helper) {
        ProcessingBlockEntity press = cranked(helper, ModBlocks.MOSS_PRESS.get(), new ItemStack(Items.CLAY_BALL, 64));
        press.selectRecipe(CLAY_X4);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(turn(helper, player) == 32 && output(press).is(Items.CLAY) && input(press).getCount() == 60
                && CLAY_X4.equals(press.getSelectedRecipeId()), "x4 stays selected; 128 offered, 32 accepted");
        helper.assertTrue(turn(helper, player) == 0, "second turn in the same tick: cooldown");
        helper.runAfterDelay(HandCrankBlock.COOLDOWN_TICKS, () -> {
            helper.assertTrue(turn(helper, player) == 32 && output(press).getCount() == 2
                    && CLAY_X4.equals(press.getSelectedRecipeId()), "after the cooldown the crank turns again");
            helper.assertTrue(crankAngle(helper) == 2, "two successful turns: handle at 180°");
            helper.succeed();
        });
    }

    // ---- Environment (Phase 5). Structure "empty7" (7x7x7 air), centre C; GameTest world = flat plains ----

    private static final String EMPTY7 = "empty7";
    private static final BlockPos C = new BlockPos(3, 3, 3);
    /** Verification recipe: warm..hot and humidity <= normal (rotten flesh → leather, 8 μMoE). */
    private static final ResourceLocation COMBINED = Terraformoss.id("pressing/test/combined_rotten_flesh");
    private static final BlockState LIT_CAMPFIRE = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
    private static final BlockState UNLIT_CAMPFIRE = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false);

    private static EnvironmentBreakdown sample(GameTestHelper helper) {
        return EnvironmentSampler.sample(helper.getLevel(), helper.absolutePos(C));
    }

    /** Places {@code state} at {@code offset} from C, samples C, removes it again. */
    private static EnvironmentSnapshot withBlock(GameTestHelper helper, BlockPos offset, BlockState state) {
        BlockPos pos = C.offset(offset);
        helper.setBlock(pos, state);
        EnvironmentSnapshot result = sample(helper).result();
        helper.setBlock(pos, Blocks.AIR);
        return result;
    }

    /** T01 / T02 / T03 / T04 and attenuation: single sources change the levels as specified. */
    @GameTest(template = EMPTY7)
    public static void environmentSourcesChangeTemperatureAndHumidity(GameTestHelper helper) {
        EnvironmentBreakdown base = sample(helper);
        helper.assertTrue(base.complete() && base.result().equals(EnvironmentSnapshot.NORMAL),
                "flat plains: normal / normal, got " + base);

        BlockState lava = Blocks.LAVA.defaultBlockState();
        helper.assertTrue(withBlock(helper, new BlockPos(1, 0, 0), lava).equals(EnvironmentSnapshot.of(3, -2)),
                "T01 lava at distance 1: +3 / -2 (scorching / arid)");
        helper.assertTrue(withBlock(helper, new BlockPos(0, 2, 0), lava).equals(EnvironmentSnapshot.of(2, -1)),
                "lava at distance 2 (above): +2 / -1");
        helper.assertTrue(withBlock(helper, new BlockPos(1, -1, 1), lava).equals(EnvironmentSnapshot.of(1, 0)),
                "lava at distance 3: +1 / 0 (-2 humidity faded out)");
        helper.assertTrue(withBlock(helper, new BlockPos(2, 0, 2), lava).equals(base.result()),
                "lava at distance 4: no effect");
        helper.assertTrue(withBlock(helper, BlockPos.ZERO, lava).equals(base.result()), "the centre itself is excluded");

        helper.assertTrue(withBlock(helper, new BlockPos(0, 0, 1), Blocks.ICE.defaultBlockState()).temperature()
                == TemperatureLevel.COOL, "T02 ice: -1 (cool)");
        helper.assertTrue(withBlock(helper, new BlockPos(0, 0, 1), Blocks.PACKED_ICE.defaultBlockState()).temperature()
                == TemperatureLevel.COLD, "packed ice: -2 (cold)");
        helper.assertTrue(withBlock(helper, new BlockPos(0, 0, 1), Blocks.BLUE_ICE.defaultBlockState()).temperature()
                == TemperatureLevel.FREEZING, "blue ice: -3 (freezing)");
        helper.assertTrue(withBlock(helper, new BlockPos(-1, 0, 0), Blocks.WATER.defaultBlockState())
                .equals(EnvironmentSnapshot.of(0, 2)), "T03 water: +2 humidity (saturated); cools at most to normal");
        helper.assertTrue(withBlock(helper, new BlockPos(0, 0, -1), LIT_CAMPFIRE).equals(EnvironmentSnapshot.of(2, -1)),
                "lit campfire: +2 / -1 (hot / dry), at most hot");
        // limit: with lava (scorching) nearby a campfire changes nothing, water does not cool below normal
        helper.setBlock(C.offset(1, 0, 0), Blocks.LAVA);
        helper.setBlock(C.offset(-1, 0, 0), Blocks.WATER);
        helper.assertTrue(sample(helper).result().equals(EnvironmentSnapshot.of(3, 0)),
                "lava (+3, -2) + water (cannot cool normal base, +2): scorching / normal, got " + sample(helper).result());
        helper.setBlock(C.offset(1, 0, 0), Blocks.AIR);
        helper.setBlock(C.offset(-1, 0, 0), Blocks.AIR);
        helper.assertTrue(withBlock(helper, new BlockPos(0, 0, -1), UNLIT_CAMPFIRE).equals(base.result()),
                "T04 extinguished campfire: no heat");
        helper.setBlock(C.offset(0, -1, -1), Blocks.NETHERRACK); // fire needs support (not a source itself)
        helper.assertTrue(withBlock(helper, new BlockPos(0, 0, -1), Blocks.FIRE.defaultBlockState()).temperature()
                == TemperatureLevel.HOT, "fire: +2 (hot)");
        helper.succeed();
    }

    /** T05: many sources of the same kind do not stack; heating and cooling combine. */
    @GameTest(template = EMPTY7)
    public static void environmentSourcesDoNotStack(GameTestHelper helper) {
        for (BlockPos offset : new BlockPos[] {new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1)}) {
            helper.setBlock(C.offset(offset), Blocks.LAVA.defaultBlockState());
        }
        helper.assertTrue(sample(helper).result().temperature() == TemperatureLevel.SCORCHING
                && sample(helper).heating() == 3, "three adjacent lava blocks: still +3");
        helper.setBlock(C.offset(new BlockPos(0, 0, -1)), Blocks.BLUE_ICE);
        EnvironmentBreakdown both = sample(helper);
        helper.assertTrue(both.heating() == 3 && both.cooling() == -3 && both.result().temperature() == TemperatureLevel.NORMAL,
                "strongest heating (+3) and strongest cooling (-3) combine to normal");
        helper.succeed();
    }

    private static ProcessingBlockEntity environmentPress(GameTestHelper helper, BlockState heater) {
        helper.setBlock(C.offset(1, 0, 0), heater);
        helper.setBlock(C, ModBlocks.MOSS_PRESS.get());
        ProcessingBlockEntity press = helper.getBlockEntity(C);
        setInput(press, new ItemStack(Items.ROTTEN_FLESH, 4));
        return press;
    }

    private static void setHeater(GameTestHelper helper, ProcessingBlockEntity press, BlockState heater) {
        helper.setBlock(C.offset(1, 0, 0), heater);
        press.invalidateEnvironmentCache(); // the cache itself is covered by environmentCacheDelaysChanges
    }

    /** T06-T09, T11: unmet → no MoE; met → runs; change mid-way → paused with progress kept; back → resumes. */
    @GameTest(template = EMPTY7)
    public static void environmentConditionPausesAndResumes(GameTestHelper helper) {
        ProcessingBlockEntity press = environmentPress(helper, UNLIT_CAMPFIRE);
        helper.assertTrue(COMBINED.equals(press.getSelectedRecipeId()), "single candidate selected automatically");
        helper.assertTrue(press.acceptMoe(4) == 0 && press.getProgress() == 0, "T06 normal temperature: condition not met, no MoE");

        setHeater(helper, press, LIT_CAMPFIRE);
        helper.assertTrue(press.acceptMoe(4) == 4 && press.getProgress() == 4, "T07 lit campfire → hot / dry: accepted");

        setHeater(helper, press, UNLIT_CAMPFIRE);
        helper.assertTrue(press.acceptMoe(4) == 0 && press.getProgress() == 4 && input(press).getCount() == 4
                && output(press).isEmpty(), "T08 condition lost: paused, progress and input kept");
        helper.assertTrue(COMBINED.equals(press.getSelectedRecipeId()), "T11 selection unchanged");

        setHeater(helper, press, LIT_CAMPFIRE);
        helper.assertTrue(press.acceptMoe(100) == 4 && output(press).is(Items.LEATHER) && input(press).getCount() == 3,
                "T09 condition back: resumes and completes (4 + 4 μMoE)");
        helper.succeed();
    }

    /** T10: no MoE and no hunger from the hand crank while the condition is not met. */
    @GameTest(template = EMPTY7)
    public static void crankUsesNoFoodWhenEnvironmentUnmet(GameTestHelper helper) {
        ProcessingBlockEntity press = environmentPress(helper, UNLIT_CAMPFIRE);
        BlockPos crank = C.above();
        helper.setBlock(crank, crank(Direction.DOWN));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        long accepted = HandCrankBlock.turn(helper.getLevel(), helper.absolutePos(crank), helper.getBlockState(crank), player);
        helper.assertTrue(accepted == 0 && player.getFoodData().getExhaustionLevel() == 0 && press.getProgress() == 0,
                "condition not met: crank supplies nothing and uses no food");
        helper.succeed();
    }

    /** Cache: a change becomes visible only after EnvironmentCache.TTL_TICKS. */
    @GameTest(template = EMPTY7, timeoutTicks = 300)
    public static void environmentCacheDelaysChanges(GameTestHelper helper) {
        ProcessingBlockEntity press = environmentPress(helper, UNLIT_CAMPFIRE);
        helper.assertTrue(press.acceptMoe(4) == 0, "not met; the environment is now cached");
        helper.setBlock(C.offset(1, 0, 0), LIT_CAMPFIRE); // no invalidation
        helper.assertTrue(press.acceptMoe(4) == 0, "within the cache period the old (cold) value is used");
        helper.runAfterDelay(EnvironmentCache.TTL_TICKS + 1, () -> {
            helper.assertTrue(press.acceptMoe(4) == 4, "after the cache period the campfire counts");
            helper.succeed();
        });
    }

    private static ProcessingBlockEntity place(GameTestHelper helper, Block machine) {
        helper.setBlock(POS, Blocks.AIR);
        helper.setBlock(POS, machine);
        return helper.getBlockEntity(POS);
    }

    private static ProcessingBlockEntity reload(GameTestHelper helper, ProcessingBlockEntity original, CompoundTag tag) {
        BlockEntity loaded = BlockEntity.loadStatic(original.getBlockPos(), original.getBlockState(), tag,
                helper.getLevel().registryAccess());
        helper.assertTrue(loaded instanceof ProcessingBlockEntity, "reloaded as a processing machine");
        ProcessingBlockEntity copy = (ProcessingBlockEntity) loaded;
        copy.setLevel(helper.getLevel());
        return copy;
    }

    /** Puts {@code input} into a fresh {@code machine}; expects {@code result} after exactly {@code cost} μMoE. */
    private static void assertProcess(GameTestHelper helper, Block machine, ItemStack input, long cost,
                                      @Nullable ItemStack result) {
        ProcessingBlockEntity be = place(helper, machine);
        be.getInventory().setStackInSlot(ProcessingBlockEntity.INPUT_SLOT, input.copy());
        String what = machine.getName().getString() + " / " + input;
        if (result == null) {
            helper.assertTrue(be.acceptMoe(1_000_000) == 0 && output(be).isEmpty(), what + ": must not process");
            return;
        }
        helper.assertTrue(be.acceptMoe(cost - 1) == cost - 1 && output(be).isEmpty(), what + ": not done before " + cost);
        helper.assertTrue(be.acceptMoe(1_000_000) == 1, what + ": exactly " + cost + " μMoE needed");
        helper.assertTrue(ItemStack.matches(output(be), result), what + ": expected " + result + ", got " + output(be));
    }

    private static ItemStack input(ProcessingBlockEntity machine) {
        return machine.getInventory().getStackInSlot(ProcessingBlockEntity.INPUT_SLOT);
    }

    private static ItemStack output(ProcessingBlockEntity machine) {
        return machine.getInventory().getStackInSlot(ProcessingBlockEntity.OUTPUT_SLOT);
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
