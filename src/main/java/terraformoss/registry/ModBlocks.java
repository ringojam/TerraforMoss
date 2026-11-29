package terraformoss.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;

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
