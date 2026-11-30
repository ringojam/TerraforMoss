package terraformoss.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;
import terraformoss.content.block.CuttingBoardBlock;
import terraformoss.content.block.DryingRackBlock;
import terraformoss.content.block.EnvironmentalTransformBlock;
import terraformoss.content.block.GrinderBlock;
import terraformoss.content.block.HandCrankBlock;
import terraformoss.content.block.ProcessingBlock;
import terraformoss.recipe.ProcessingKind;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Terraformoss.MOD_ID);

    // ---- 多重苔石 (n-fold moss stone) -------------------------------------------------------------
    // 1重 = vanilla moss block (not registered). 2..16 are registered as terraformoss:moss_stone_<n>.
    // 16 is a provisional implementation limit, not a final design decision.

    public static final int MIN_MOSS_STONE_FOLD = 2;
    public static final int MAX_MOSS_STONE_FOLD = 16;

    private static final List<DeferredBlock<Block>> MOSS_STONES = registerMossStones();

    // ---- 苔鉱石 (moss ores) -------------------------------------------------------------------------
    // Properties are copied from comparable vanilla ores (provisional, see docs/implementation-status.md).
    // Drops are defined by loot tables (datagen), mining tiers by block tags.

    public static final DeferredBlock<DropExperienceBlock> MOSS_ORE = BLOCKS.register("moss_ore",
            () -> new DropExperienceBlock(UniformInt.of(0, 2), BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE)));
    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_MOSS_ORE = BLOCKS.register("deepslate_moss_ore",
            () -> new DropExperienceBlock(UniformInt.of(0, 2),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_COAL_ORE)));

    public static final DeferredBlock<Block> DENSE_MOSS_ORE =
            BLOCKS.registerSimpleBlock("dense_moss_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));
    public static final DeferredBlock<Block> DEEPSLATE_DENSE_MOSS_ORE = BLOCKS.registerSimpleBlock(
            "deepslate_dense_moss_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE));

    public static final DeferredBlock<Block> INDUSTRIAL_MOSS_ORE =
            BLOCKS.registerSimpleBlock("industrial_moss_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_ORE));
    public static final DeferredBlock<Block> DEEPSLATE_INDUSTRIAL_MOSS_ORE = BLOCKS.registerSimpleBlock(
            "deepslate_industrial_moss_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE));
    /** Guarded by piglins via the {@code minecraft:guarded_by_piglins} block tag (vanilla behaviour). */
    public static final DeferredBlock<Block> NETHER_INDUSTRIAL_MOSS_ORE = BLOCKS.registerSimpleBlock(
            "nether_industrial_moss_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.NETHER_QUARTZ_ORE));

    /** Creative tab / iteration order. */
    public static final List<DeferredBlock<? extends Block>> ORES = List.of(
            MOSS_ORE, DEEPSLATE_MOSS_ORE,
            DENSE_MOSS_ORE, DEEPSLATE_DENSE_MOSS_ORE,
            INDUSTRIAL_MOSS_ORE, DEEPSLATE_INDUSTRIAL_MOSS_ORE, NETHER_INDUSTRIAL_MOSS_ORE);

    // ---- Machines (Tier 1, manual) ------------------------------------------------------------------
    // All share ProcessingBlock / ProcessingBlockEntity / ProcessingMenu; only constructor arguments differ.
    // Properties are provisional. Wooden machines: axe; stone machines: pickaxe; all drop by hand too.

    /** 苔プレス機 (moss press): wooden frame and pressing plates. GUI work button. */
    public static final DeferredBlock<ProcessingBlock> MOSS_PRESS = BLOCKS.register("moss_press",
            () -> new ProcessingBlock(machineProperties(MapColor.WOOD, SoundType.WOOD), ProcessingKind.PRESSING,
                    ModBlockEntities.MOSS_PRESS, ModMenus.MOSS_PRESS, () -> SoundEvents.PISTON_EXTEND));

    /** 苔粉砕機 (moss grinder): stone mill. Powered by jumping on top (Tier 1 only), no work button. */
    public static final DeferredBlock<GrinderBlock> MOSS_GRINDER = BLOCKS.register("moss_grinder",
            () -> new GrinderBlock(machineProperties(MapColor.STONE, SoundType.STONE), ProcessingKind.GRINDING,
                    ModBlockEntities.MOSS_GRINDER, ModMenus.MOSS_GRINDER, () -> SoundEvents.GRINDSTONE_USE));

    /** 苔成形台 (moss forming table): wooden workbench with tools. GUI work button. */
    public static final DeferredBlock<ProcessingBlock> MOSS_FORMING_TABLE = BLOCKS.register("moss_forming_table",
            () -> new ProcessingBlock(machineProperties(MapColor.WOOD, SoundType.WOOD), ProcessingKind.FORMING,
                    ModBlockEntities.MOSS_FORMING_TABLE, ModMenus.MOSS_FORMING_TABLE,
                    () -> SoundEvents.UI_STONECUTTER_TAKE_RESULT));

    /** Creative tab / iteration order. */
    public static final List<DeferredBlock<? extends ProcessingBlock>> MACHINES =
            List.of(MOSS_PRESS, MOSS_GRINDER, MOSS_FORMING_TABLE);

    // ---- Power sources (Tier 1) ---------------------------------------------------------------------

    /** ハンドクランク (hand crank): attached directly to one machine, 128 μMoE per turn. Provisional properties. */
    public static final DeferredBlock<HandCrankBlock> HAND_CRANK = BLOCKS.register("hand_crank",
            () -> new HandCrankBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    // ---- Environmental transformation (Phase 6) -------------------------------------------------------
    // Inputs are EnvironmentalTransformBlock with random ticks; what they become is data
    // (recipe/environmental_transformation/). Results are plain blocks without random ticks.
    // Properties copy vanilla clay / dirt (provisional). Shovel (tags), drop by hand too.

    /** 苔むした粘土 (mossy clay): becomes altered mossy clay when hot and humid. */
    public static final DeferredBlock<EnvironmentalTransformBlock> MOSSY_CLAY = BLOCKS.register("mossy_clay",
            () -> new EnvironmentalTransformBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).randomTicks()));
    /** 変質した苔むした粘土 (altered mossy clay, provisional name): crushed with the hammer into mossy clay dust. */
    public static final DeferredBlock<Block> ALTERED_MOSSY_CLAY = BLOCKS.registerSimpleBlock("altered_mossy_clay",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.COLOR_GREEN));
    /** 付着した土 (moss-attached dirt): becomes leaf mold when cold and humid. */
    public static final DeferredBlock<EnvironmentalTransformBlock> MOSS_ATTACHED_DIRT = BLOCKS.register(
            "moss_attached_dirt",
            () -> new EnvironmentalTransformBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).randomTicks()));
    /** 腐葉土 (leaf mold): drops leaf mold dust; silk touch drops the block. */
    public static final DeferredBlock<Block> LEAF_MOLD = BLOCKS.registerSimpleBlock("leaf_mold",
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.TERRACOTTA_BROWN));

    /** Creative tab / iteration order. */
    public static final List<DeferredBlock<? extends Block>> ENVIRONMENT_BLOCKS =
            List.of(MOSSY_CLAY, ALTERED_MOSSY_CLAY, MOSS_ATTACHED_DIRT, LEAF_MOLD);

    // ---- Primitive stations (Phase 7). Wooden, axe, drop by hand; properties provisional. ---------------

    /** 乾燥棚 (drying rack): holds one item, dries it on random ticks (terraformoss:drying). */
    public static final DeferredBlock<DryingRackBlock> DRYING_RACK = BLOCKS.register("drying_rack",
            () -> new DryingRackBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F)
                    .sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
    /** 切断台 (cutting board): holds one item, cut with a tool by right-click (terraformoss:cutting). */
    public static final DeferredBlock<CuttingBoardBlock> CUTTING_BOARD = BLOCKS.register("cutting_board",
            () -> new CuttingBoardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F)
                    .sound(SoundType.WOOD).noOcclusion().ignitedByLava()));

    /** Creative tab / iteration order. */
    public static final List<DeferredBlock<? extends Block>> STATIONS = List.of(DRYING_RACK, CUTTING_BOARD);

    private ModBlocks() {
    }

    /** The n-fold moss stone block, {@code MIN_MOSS_STONE_FOLD <= fold <= MAX_MOSS_STONE_FOLD}. */
    public static DeferredBlock<Block> mossStone(int fold) {
        if (fold < MIN_MOSS_STONE_FOLD || fold > MAX_MOSS_STONE_FOLD) {
            throw new IllegalArgumentException("No moss stone with fold " + fold);
        }
        return MOSS_STONES.get(fold - MIN_MOSS_STONE_FOLD);
    }

    /** All registered moss stones, ordered by fold (2, 3, ..., 16). */
    public static List<DeferredBlock<Block>> mossStones() {
        return MOSS_STONES;
    }

    public static String mossStoneId(int fold) {
        return "moss_stone_" + fold;
    }

    private static List<DeferredBlock<Block>> registerMossStones() {
        List<DeferredBlock<Block>> list = new ArrayList<>();
        for (int fold = MIN_MOSS_STONE_FOLD; fold <= MAX_MOSS_STONE_FOLD; fold++) {
            list.add(BLOCKS.registerSimpleBlock(mossStoneId(fold), mossStoneProperties()));
        }
        return Collections.unmodifiableList(list);
    }

    private static BlockBehaviour.Properties machineProperties(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.0F).sound(sound);
    }

    /**
     * Provisional: a plain solid block with moss-block feel. Plain {@link Block} = no bone meal, no random tick,
     * no gravity, no light. Normal piston behaviour (unlike vanilla moss, which is destroyed by pistons).
     */
    private static BlockBehaviour.Properties mossStoneProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GREEN)
                .strength(0.5F)
                .sound(SoundType.MOSS);
    }
}
