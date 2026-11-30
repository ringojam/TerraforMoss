package terraformoss.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import terraformoss.Terraformoss;
import terraformoss.content.block.CuttingBoardBlock;
import terraformoss.content.block.DryingRackBlock;
import terraformoss.content.blockentity.ItemHolderBlockEntity;
import net.minecraft.world.item.crafting.Ingredient;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.environment.EnvironmentalTransformation;
import terraformoss.environment.EnvironmentalTransformation.Result;
import terraformoss.recipe.DryingRecipe;
import terraformoss.recipe.StationRecipes;
import terraformoss.registry.ModBlockEntities;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;
import terraformoss.registry.ModTags;

/**
 * Phase 7: drying rack, cutting board, knife. Interactions go through the block state's real
 * {@code useItemOn} / {@code useWithoutItem}; drying through {@link DryingRackBlock#dry} and the real
 * {@code randomTick} callback (no waiting for real random ticks). GameTest world = flat plains (normal / normal).
 */
@GameTestHolder(Terraformoss.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StationGameTests {
    private static final String EMPTY = "empty";
    private static final String EMPTY7 = "empty7";
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final BlockPos C = new BlockPos(3, 3, 3);
    private static final BlockState LIT_CAMPFIRE = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);

    private StationGameTests() {
    }

    // ---- Drying rack ----------------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void rackPutTakeAndRefuse(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.DRYING_RACK.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MOSS_FIBER.get(), 5));
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).getItem().is(ModItems.MOSS_FIBER.get())
                && holder(helper, POS).getItem().getCount() == 1, "one moss fiber on the rack");
        helper.assertTrue(player.getMainHandItem().getCount() == 4, "one taken from the hand");
        helper.assertTrue(helper.getBlockState(POS).getValue(DryingRackBlock.DRYING)
                && helper.getBlockState(POS).isRandomlyTicking(), "waiting to dry: random ticks on");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 3));
        helper.assertTrue(click(helper, POS, player) == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION,
                "full rack: refused");
        helper.assertTrue(player.getMainHandItem().getCount() == 3
                && holder(helper, POS).getItem().is(ModItems.MOSS_FIBER.get()), "nothing moved");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).isEmpty() && player.getInventory().countItem(ModItems.MOSS_FIBER.get()) == 1,
                "bare hand takes the (unprocessed) item");
        helper.assertFalse(helper.getBlockState(POS).getValue(DryingRackBlock.DRYING), "empty: no random ticks");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).getItem().is(Items.DIRT)
                && !helper.getBlockState(POS).isRandomlyTicking(), "any item can be put; no recipe → no random ticks");
        helper.assertTrue(DryingRackBlock.dry(helper.getLevel(), helper.absolutePos(POS), helper.getBlockState(POS), 0.0F)
                == Result.NO_RECIPE, "no drying recipe: nothing computed");
        helper.succeed();
    }

    @GameTest(template = EMPTY7)
    public static void rackDriesOnlyWhenHotAndDry(GameTestHelper helper) {
        helper.setBlock(C, ModBlocks.DRYING_RACK.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MOSS_FIBER.get()));
        click(helper, C, player);
        helper.assertTrue(dry(helper) == Result.CONDITION_UNMET, "plains: normal temperature → not dried");
        helper.setBlock(C.offset(1, 0, 0), LIT_CAMPFIRE);
        helper.setBlock(C.offset(-1, 0, 0), Blocks.WATER);
        helper.assertTrue(dry(helper) == Result.CONDITION_UNMET, "campfire + water: hot but humid → not dried");
        helper.assertTrue(holder(helper, C).getItem().is(ModItems.MOSS_FIBER.get()), "still moss fiber");

        helper.setBlock(C.offset(-1, 0, 0), Blocks.AIR); // campfire only: hot / dry
        BlockState state = helper.getBlockState(C);
        state.randomTick(helper.getLevel(), helper.absolutePos(C), helper.getLevel().getRandom()); // real callback
        helper.assertTrue(holder(helper, C).getItem().is(ModItems.DRIED_MOSS_FIBER.get())
                && holder(helper, C).getItem().getCount() == 1, "hot / dry: dried moss fiber");
        helper.assertFalse(helper.getBlockState(C).getValue(DryingRackBlock.DRYING), "finished: random ticks off");
        helper.assertTrue(dry(helper) == Result.NO_RECIPE, "no second processing of the result");
        helper.assertTrue(DryingRackBlock.playsBakedSound(StationRecipes.drying(helper.getLevel().getRecipeManager(),
                new ItemStack(ModItems.MOSS_FIBER.get())).orElseThrow().value()), "hot recipe: baked sound on completion");
        helper.assertFalse(DryingRackBlock.playsBakedSound(new DryingRecipe(Ingredient.of(Items.DIRT),
                new ItemStack(Items.COARSE_DIRT), new EnvironmentCondition(Optional.of(TemperatureLevel.COOL),
                Optional.empty(), Optional.empty(), Optional.empty()), 1.0F)), "cool minimum: no sound");
        helper.assertFalse(DryingRackBlock.playsBakedSound(new DryingRecipe(Ingredient.of(Items.DIRT),
                new ItemStack(Items.COARSE_DIRT), new EnvironmentCondition(Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.of(HumidityLevel.DRY)), 1.0F)), "no temperature minimum: no sound");
        helper.assertTrue(DryingRackBlock.playsBakedSound(new DryingRecipe(Ingredient.of(Items.DIRT),
                new ItemStack(Items.COARSE_DIRT), new EnvironmentCondition(Optional.of(TemperatureLevel.NORMAL),
                Optional.empty(), Optional.empty(), Optional.empty()), 1.0F)), "normal minimum: sound");

        // planks → dried planks (cutting board material)
        holder(helper, C).setItem(new ItemStack(Items.OAK_PLANKS));
        helper.getLevel().setBlock(helper.absolutePos(C), helper.getBlockState(C).setValue(DryingRackBlock.DRYING, true), 3);
        helper.assertTrue(dry(helper) == Result.TRANSFORMED && holder(helper, C).getItem().is(ModItems.DRIED_PLANKS.get()),
                "oak planks → dried planks");
        helper.setBlock(C.offset(1, 0, 0), Blocks.AIR);
        helper.succeed();
    }

    /** The shared check never reads unloaded chunks: an unloaded position is incomplete → nothing dries. */
    @GameTest(template = EMPTY)
    public static void incompleteEnvironmentNeverDries(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos far = helper.absolutePos(POS).offset(1_000_000, 0, 0);
        helper.assertFalse(level.isLoaded(far), "test position must be unloaded");
        EnvironmentCondition any = new EnvironmentCondition(Optional.of(TemperatureLevel.FREEZING), Optional.empty(),
                Optional.empty(), Optional.empty()); // every temperature
        helper.assertTrue(EnvironmentalTransformation.evaluate(level, far, any, 1.0F, 0.0F)
                == Result.ENVIRONMENT_INCOMPLETE, "unloaded → incomplete");
        helper.assertFalse(level.isLoaded(far), "and still not loaded (no forced loading)");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void rackAndBoardDropContentsOnce(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.DRYING_RACK.get());
        holder(helper, POS).setItem(new ItemStack(ModItems.MOSS_FIBER.get()));
        helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
        helper.assertTrue(count(helper, ModItems.DRYING_RACK.get()) == 1 && count(helper, ModItems.MOSS_FIBER.get()) == 1,
                "rack: the rack and its item, once each");
        clearItems(helper);

        helper.setBlock(POS, ModBlocks.CUTTING_BOARD.get());
        holder(helper, POS).setItem(new ItemStack(ModItems.MOSS_FIBER.get(), 2));
        helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
        helper.assertTrue(count(helper, ModItems.CUTTING_BOARD.get()) == 1 && count(helper, ModItems.MOSS_FIBER.get()) == 2,
                "board: the board and its whole result stack");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void heldItemIsSavedAndSynced(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.DRYING_RACK.get());
        ItemHolderBlockEntity rack = holder(helper, POS);
        rack.setItem(new ItemStack(ModItems.MOSS_FIBER.get()));
        var registries = helper.getLevel().registryAccess();

        CompoundTag saved = rack.saveWithFullMetadata(registries);
        BlockEntity loaded = BlockEntity.loadStatic(rack.getBlockPos(), rack.getBlockState(), saved, registries);
        helper.assertTrue(loaded instanceof ItemHolderBlockEntity copy && copy.getItem().is(ModItems.MOSS_FIBER.get()),
                "world save / reload keeps the item");

        // Client copy: chunk data (update tag) and the change packet, through the same default handlers as the client
        ItemHolderBlockEntity client = new ItemHolderBlockEntity(ModBlockEntities.DRYING_RACK.get(), rack.getBlockPos(),
                rack.getBlockState());
        client.handleUpdateTag(rack.getUpdateTag(registries), registries);
        helper.assertTrue(client.getItem().is(ModItems.MOSS_FIBER.get()), "initial sync carries the item");
        rack.removeItem();
        helper.assertTrue(rack.getUpdatePacket() instanceof ClientboundBlockEntityDataPacket packet
                && !packet.getTag().isEmpty(), "the change packet is never empty (an empty one is ignored)");
        client.onDataPacket(null, (ClientboundBlockEntityDataPacket) rack.getUpdatePacket(), registries);
        helper.assertTrue(client.isEmpty(), "taking the item clears it on the client too");
        rack.setItem(new ItemStack(ModItems.DRIED_MOSS_FIBER.get()));
        client.onDataPacket(null, (ClientboundBlockEntityDataPacket) rack.getUpdatePacket(), registries);
        helper.assertTrue(client.getItem().is(ModItems.DRIED_MOSS_FIBER.get()), "a new item shows up on the client");
        helper.succeed();
    }

    // ---- Cutting board and knife --------------------------------------------------------------------------

    @GameTest(template = EMPTY)
    public static void boardCutsOnlyWithTheRightTool(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CUTTING_BOARD.get().defaultBlockState().setValue(CuttingBoardBlock.FACING,
                Direction.EAST));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MOSS_BALL.get(), 3));
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).getItem().getCount() == 1 && player.getMainHandItem().getCount() == 2,
                "one moss ball on the board");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertTrue(click(helper, POS, player) == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                && holder(helper, POS).getItem().is(ModItems.MOSS_BALL.get()), "a stick does not cut");

        ItemStack knife = new ItemStack(ModItems.KNIFE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, knife);
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).getItem().is(ModItems.MOSS_FIBER.get())
                && holder(helper, POS).getItem().getCount() == 2, "knife: 1 moss ball → 2 moss fiber, kept on the board");
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "knife durability -1");
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).getItem().getCount() == 2 && player.getMainHandItem().getDamageValue() == 1,
                "a result stack is not cut again; no durability used");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).isEmpty() && player.getInventory().countItem(ModItems.MOSS_FIBER.get()) == 2,
                "bare hand takes both fibers");

        // no recipe for dirt: knife untouched
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        click(helper, POS, player);
        ItemStack fresh = new ItemStack(ModItems.KNIFE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, fresh);
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).getItem().is(Items.DIRT) && player.getMainHandItem().getDamageValue() == 0,
                "failed cut: no durability used");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void knifeBreaksOnItsLastCut(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.CUTTING_BOARD.get());
        holder(helper, POS).setItem(new ItemStack(ModItems.MOSS_BALL.get()));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack knife = new ItemStack(ModItems.KNIFE.get());
        knife.setDamageValue(knife.getMaxDamage() - 1); // last use
        player.setItemInHand(InteractionHand.MAIN_HAND, knife);
        click(helper, POS, player);
        helper.assertTrue(holder(helper, POS).getItem().is(ModItems.MOSS_FIBER.get()), "the last cut still works");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "and the knife breaks (vanilla)");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void stationRecipesAndKnife(GameTestHelper helper) {
        ItemStack s = new ItemStack(Items.STICK);
        ItemStack t = new ItemStack(Items.STRING);
        ItemStack p = new ItemStack(Items.OAK_PLANKS);
        ItemStack e = ItemStack.EMPTY;
        assertCrafts(helper, List.of(s, s, s, t, e, t, p, e, p), 3, ModItems.DRYING_RACK.get());
        ItemStack d = new ItemStack(ModItems.DRIED_PLANKS.get());
        assertCrafts(helper, List.of(d, d, d), 3, ModItems.CUTTING_BOARD.get());
        assertCrafts(helper, List.of(p, p, p), 3, Items.OAK_SLAB); // vanilla slabs still work (no conflict)
        assertCrafts(helper, List.of(new ItemStack(Items.FLINT), s), 2, ModItems.KNIFE.get());

        ItemStack knife = new ItemStack(ModItems.KNIFE.get());
        helper.assertTrue(knife.getMaxStackSize() == 1 && knife.getMaxDamage() == 64 && knife.is(ModTags.Items.KNIVES),
                "knife: stack 1, durability 64, #terraformoss:knives");
        BlockState stone = Blocks.STONE.defaultBlockState();
        helper.assertTrue(knife.getDestroySpeed(stone) == 1.0F && !knife.isCorrectToolForDrops(stone),
                "no mining ability");
        helper.succeed();
    }

    // ---- Helpers -----------------------------------------------------------------------------------------

    /** Right-click like vanilla: useItemOn with the held item; PASS_TO_DEFAULT → useWithoutItem. */
    private static ItemInteractionResult click(GameTestHelper helper, BlockPos pos, Player player) {
        BlockPos abs = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        BlockState state = helper.getBlockState(pos);
        ItemInteractionResult result = state.useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                InteractionHand.MAIN_HAND, hit);
        if (result == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            helper.getBlockState(pos).useWithoutItem(helper.getLevel(), player, hit);
        }
        return result;
    }

    private static Result dry(GameTestHelper helper) {
        return DryingRackBlock.dry(helper.getLevel(), helper.absolutePos(C), helper.getBlockState(C), 0.0F);
    }

    private static ItemHolderBlockEntity holder(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos);
    }

    private static List<ItemEntity> items(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8));
    }

    private static int count(GameTestHelper helper, Item item) {
        return items(helper).stream().filter(entity -> entity.getItem().is(item))
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void clearItems(GameTestHelper helper) {
        items(helper).forEach(ItemEntity::discard);
    }

    private static void assertCrafts(GameTestHelper helper, List<ItemStack> row, int width, ItemLike result) {
        List<ItemStack> grid = new ArrayList<>(row);
        int height = (grid.size() + width - 1) / width;
        while (grid.size() < width * height) {
            grid.add(ItemStack.EMPTY);
        }
        ServerLevel level = helper.getLevel();
        CraftingInput input = CraftingInput.of(width, height, grid);
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        ItemStack crafted = recipe.map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(result.asItem()), "expected " + result.asItem() + ", got " + crafted);
    }
}
