package terraformoss.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import terraformoss.Terraformoss;
import terraformoss.content.building.BuildingMaterialSet.Category;
import terraformoss.content.building.BuildingMaterialSet.Shape;
import terraformoss.registry.BuildingBlocks;
import terraformoss.registry.ModCreativeTabs;
import terraformoss.registry.ModItems;

/** Phase B1 building materials: drops, placement, vanilla shape behaviour, creative tabs. */
@GameTestHolder(Terraformoss.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BuildingBlockGameTests {
    private static final String EMPTY = "empty";
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private BuildingBlockGameTests() {
    }

    /** Every block drops itself once with the right tool; a double slab drops two slabs. */
    @GameTest(template = EMPTY)
    public static void everyBuildingBlockDropsItself(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        int checked = 0;
        for (BuildingBlocks.Entry entry : BuildingBlocks.entries()) {
            ItemStack tool = entry.set().category() == Category.CORK ? axe : pickaxe;
            for (var e : entry.blocks().entrySet()) {
                Block block = e.getValue().get();
                assertSingleDrop(helper, block.defaultBlockState(), tool, block.asItem(), 1);
                if (e.getKey() == Shape.SLAB) {
                    assertSingleDrop(helper, block.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), tool,
                            block.asItem(), 2);
                }
                checked++;
            }
        }
        helper.assertTrue(checked == 381, "checked " + checked);
        helper.succeed();
    }

    /** The marble pillar is placed along the axis of the clicked face (X / Y / Z), like vanilla logs. */
    @GameTest(template = EMPTY)
    public static void marblePillarPlacesOnAllAxes(GameTestHelper helper) {
        Block pillar = BuildingBlocks.entry("marble_pillar").base().get();
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        BlockPos support = new BlockPos(0, 1, 0);
        for (Direction face : new Direction[] {Direction.EAST, Direction.UP, Direction.SOUTH}) {
            helper.setBlock(support, Blocks.STONE);
            ItemStack stack = new ItemStack(pillar);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockPos clicked = helper.absolutePos(support);
            stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(clicked).relative(face, 0.5), face, clicked, false)));
            BlockPos placed = support.relative(face);
            helper.assertBlockPresent(pillar, placed);
            helper.assertTrue(helper.getBlockState(placed).getValue(RotatedPillarBlock.AXIS) == face.getAxis(),
                    "axis for face " + face);
            helper.setBlock(placed, Blocks.AIR);
        }
        helper.succeed();
    }

    /** Cork sheets are 1/16 high and, like carpets, need a block below (they break when it is removed). */
    @GameTest(template = EMPTY)
    public static void corkSheetNeedsSupport(GameTestHelper helper) {
        for (BuildingBlocks.Entry entry : BuildingBlocks.entries(Category.CORK)) {
            Block sheet = entry.blocks().get(Shape.SHEET).get();
            helper.setBlock(POS.below(), Blocks.STONE);
            helper.setBlock(POS, sheet);
            helper.assertBlockPresent(sheet, POS);
            double height = helper.getBlockState(POS).getShape(helper.getLevel(), helper.absolutePos(POS)).max(
                    Direction.Axis.Y);
            helper.assertTrue(Math.abs(height - 1.0 / 16) < 1e-6, "sheet height " + height);
            helper.assertFalse(sheet.defaultBlockState().canSurvive(helper.getLevel(), helper.absolutePos(new BlockPos(0, 2, 0))),
                    "sheet must not survive on air");
            helper.setBlock(POS.below(), Blocks.AIR);
            helper.assertBlockNotPresent(sheet, POS);
        }
        helper.succeed();
    }

    /** Walls connect to vanilla walls (minecraft:walls tag); stairs, slabs and walls can be waterlogged. */
    @GameTest(template = EMPTY)
    public static void wallsConnectAndShapesWaterlog(GameTestHelper helper) {
        Block marbleWall = BuildingBlocks.entry("marble").blocks().get(Shape.WALL).get();
        Block brickWall = BuildingBlocks.entry("red_bricks").blocks().get(Shape.WALL).get();
        helper.setBlock(new BlockPos(0, 1, 1), marbleWall);
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.COBBLESTONE_WALL);
        helper.setBlock(new BlockPos(2, 1, 1), brickWall);
        helper.assertTrue(helper.getBlockState(new BlockPos(0, 1, 1)).getValue(WallBlock.EAST_WALL) != WallSide.NONE,
                "marble wall connects to the cobblestone wall");
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 1)).getValue(WallBlock.WEST_WALL) != WallSide.NONE,
                "brick wall connects to the cobblestone wall");

        BuildingBlocks.Entry marble = BuildingBlocks.entry("marble");
        for (Shape shape : new Shape[] {Shape.STAIRS, Shape.SLAB, Shape.WALL}) {
            BlockState state = marble.blocks().get(shape).get().defaultBlockState()
                    .setValue(BlockStateProperties.WATERLOGGED, true);
            helper.setBlock(POS.above(), state);
            helper.assertTrue(helper.getLevel().getFluidState(helper.absolutePos(POS.above())).is(Fluids.WATER),
                    "waterlogged " + shape);
            helper.setBlock(POS.above(), Blocks.AIR);
        }
        helper.succeed();
    }

    /**
     * The building tab lists exactly the 381 building blocks in definition order; the main tab keeps its
     * content without them, and no vanilla tab contains them.
     */
    @GameTest(template = EMPTY)
    public static void buildingMaterialsHaveTheirOwnTab(GameTestHelper helper) {
        CreativeModeTab.ItemDisplayParameters parameters = new CreativeModeTab.ItemDisplayParameters(
                helper.getLevel().enabledFeatures(), true, helper.getLevel().registryAccess());
        List<Item> expected = new ArrayList<>();
        BuildingBlocks.entries().forEach(entry -> entry.blocks().values()
                .forEach(block -> expected.add(block.get().asItem())));
        Set<Item> building = new HashSet<>(expected);

        List<Item> buildingTab = items(ModCreativeTabs.BUILDING.get(), parameters);
        helper.assertTrue(buildingTab.equals(expected), "building tab order / content");
        helper.assertTrue(BuildingBlocks.MARBLE_BRICKS.base().get().asItem() == ModCreativeTabs.BUILDING.get()
                .getIconItem().getItem(), "icon = marble bricks");

        List<Item> mainTab = items(ModCreativeTabs.MAIN.get(), parameters);
        helper.assertTrue(mainTab.stream().noneMatch(building::contains), "main tab has no building blocks");
        helper.assertTrue(!mainTab.isEmpty() && mainTab.get(0) == ModItems.MOSS_BALL.get(), "main tab starts as before");
        helper.assertTrue(mainTab.contains(ModItems.CUTTING_BOARD.get()), "main tab keeps the existing content");

        for (var key : List.of(CreativeModeTabs.BUILDING_BLOCKS, CreativeModeTabs.COLORED_BLOCKS,
                CreativeModeTabs.NATURAL_BLOCKS, CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            List<Item> vanilla = items(BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(key), parameters);
            helper.assertTrue(vanilla.stream().noneMatch(building::contains), "vanilla tab " + key.location());
        }
        helper.succeed();
    }

    private static List<Item> items(CreativeModeTab tab, CreativeModeTab.ItemDisplayParameters parameters) {
        tab.buildContents(parameters);
        return tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
    }

    private static void assertSingleDrop(GameTestHelper helper, BlockState state, ItemStack tool, Item item, int count) {
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(POS), null, null, tool);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(item) && drops.get(0).getCount() == count,
                "drops of " + state + ": " + drops);
    }
}
