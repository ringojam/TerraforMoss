package terraformoss.registry;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;
import terraformoss.content.item.HammerItem;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Terraformoss.MOD_ID);

    // ---- 苔玉系列 (moss ball series), in compression order -------------------------------------------
    // Plain items: max stack 64 (provisional), no durability, no special use. Compression ratios and recipes
    // between them are NOT decided — they will be produced by a future machine. Do not add crafting recipes.

    public static final DeferredItem<Item> MOSS_BALL = mossBall("moss_ball");
    public static final DeferredItem<Item> LARGE_MOSS_BALL = mossBall("large_moss_ball");
    public static final DeferredItem<Item> DENSE_MOSS_BALL = mossBall("dense_moss_ball");
    public static final DeferredItem<Item> ULTRA_DENSE_MOSS_BALL = mossBall("ultra_dense_moss_ball");
    public static final DeferredItem<Item> INDUSTRIAL_MOSS_BALL = mossBall("industrial_moss_ball");
    public static final DeferredItem<Item> SUPERCOMPRESSED_MOSS_BALL = mossBall("supercompressed_moss_ball");

    public static final List<DeferredItem<Item>> MOSS_BALLS = List.of(MOSS_BALL, LARGE_MOSS_BALL, DENSE_MOSS_BALL,
            ULTRA_DENSE_MOSS_BALL, INDUSTRIAL_MOSS_BALL, SUPERCOMPRESSED_MOSS_BALL);

    // ---- Intermediate materials (Tier 1). Plain stackable items; recipes are provisional. -------------

    public static final DeferredItem<Item> MOSS_DUST = material("moss_dust");             // 苔粉末
    public static final DeferredItem<Item> MOSS_PLATE = material("moss_plate");           // 苔板
    public static final DeferredItem<Item> MOSS_PLATE_2 = material("moss_plate_2");       // 2重苔板
    public static final DeferredItem<Item> MOSS_PLATE_3 = material("moss_plate_3");       // 3重苔板
    public static final DeferredItem<Item> MOSS_GEAR = material("moss_gear");             // 苔ギア
    public static final DeferredItem<Item> MOSS_ROD = material("moss_rod");               // 苔ロッド
    // Phase 6: primitive route (environmental transformation + hammer)
    public static final DeferredItem<Item> MOSSY_CLAY_DUST = material("mossy_clay_dust"); // 苔粘土粉末（仮称）
    public static final DeferredItem<Item> LEAF_MOLD_DUST = material("leaf_mold_dust");   // 腐葉土の粉
    public static final DeferredItem<Item> LARGE_MOSS_PLATE = material("large_moss_plate"); // 大苔板

    // Phase 7: provisional materials for testing the primitive stations (not decided as casing materials)
    public static final DeferredItem<Item> MOSS_FIBER = material("moss_fiber");           // 苔繊維
    public static final DeferredItem<Item> DRIED_MOSS_FIBER = material("dried_moss_fiber"); // 乾燥苔繊維
    /** 乾燥木材: planks dried on the drying rack; material of the cutting board (user request). */
    public static final DeferredItem<Item> DRIED_PLANKS = material("dried_planks");

    /** Creative tab / iteration order. */
    public static final List<DeferredItem<Item>> MATERIALS = List.of(MOSS_DUST, MOSS_PLATE, MOSS_PLATE_2,
            MOSS_PLATE_3, MOSS_GEAR, MOSS_ROD, MOSSY_CLAY_DUST, LEAF_MOLD_DUST, LARGE_MOSS_PLATE, MOSS_FIBER,
            DRIED_MOSS_FIBER, DRIED_PLANKS);

    // ---- Tools (Phase 6) ----------------------------------------------------------------------------

    /** 苔ハンマー: stone-pickaxe mining + fast obsidian, crafting tool. Durability 131 (provisional), not repairable. */
    public static final DeferredItem<HammerItem> HAMMER = ITEMS.register("hammer",
            () -> new HammerItem(new Item.Properties()));

    /**
     * ナイフ (knife, Phase 7): a cutting tool for the cutting board (#terraformoss:knives). Durability 64
     * (provisional), stack 1, no mining or combat ability (plain item).
     */
    public static final DeferredItem<Item> KNIFE = ITEMS.registerSimpleItem("knife",
            new Item.Properties().durability(64));

    // ---- Block items --------------------------------------------------------------------------------

    private static final Map<DeferredBlock<Block>, DeferredItem<BlockItem>> MOSS_STONE_ITEMS = ModBlocks.mossStones()
            .stream()
            .collect(Collectors.toUnmodifiableMap(Function.identity(), ITEMS::registerSimpleBlockItem));

    public static final List<DeferredItem<BlockItem>> ORE_ITEMS =
            ModBlocks.ORES.stream().map(ITEMS::registerSimpleBlockItem).toList();

    public static final DeferredItem<BlockItem> MOSS_PRESS = ITEMS.registerSimpleBlockItem(ModBlocks.MOSS_PRESS);
    public static final DeferredItem<BlockItem> MOSS_GRINDER = ITEMS.registerSimpleBlockItem(ModBlocks.MOSS_GRINDER);
    public static final DeferredItem<BlockItem> MOSS_FORMING_TABLE =
            ITEMS.registerSimpleBlockItem(ModBlocks.MOSS_FORMING_TABLE);

    public static final List<DeferredItem<BlockItem>> MACHINE_ITEMS =
            List.of(MOSS_PRESS, MOSS_GRINDER, MOSS_FORMING_TABLE);

    public static final DeferredItem<BlockItem> HAND_CRANK = ITEMS.registerSimpleBlockItem(ModBlocks.HAND_CRANK);

    public static final DeferredItem<BlockItem> MOSSY_CLAY = ITEMS.registerSimpleBlockItem(ModBlocks.MOSSY_CLAY);
    public static final DeferredItem<BlockItem> ALTERED_MOSSY_CLAY =
            ITEMS.registerSimpleBlockItem(ModBlocks.ALTERED_MOSSY_CLAY);
    public static final DeferredItem<BlockItem> MOSS_ATTACHED_DIRT =
            ITEMS.registerSimpleBlockItem(ModBlocks.MOSS_ATTACHED_DIRT);
    public static final DeferredItem<BlockItem> LEAF_MOLD = ITEMS.registerSimpleBlockItem(ModBlocks.LEAF_MOLD);

    public static final DeferredItem<BlockItem> DRYING_RACK = ITEMS.registerSimpleBlockItem(ModBlocks.DRYING_RACK);
    public static final DeferredItem<BlockItem> CUTTING_BOARD = ITEMS.registerSimpleBlockItem(ModBlocks.CUTTING_BOARD);
    public static final List<DeferredItem<BlockItem>> STATION_ITEMS = List.of(DRYING_RACK, CUTTING_BOARD);

    /** Creative tab / iteration order (same as ModBlocks.ENVIRONMENT_BLOCKS). */
    public static final List<DeferredItem<BlockItem>> ENVIRONMENT_BLOCK_ITEMS =
            List.of(MOSSY_CLAY, ALTERED_MOSSY_CLAY, MOSS_ATTACHED_DIRT, LEAF_MOLD);

    private ModItems() {
    }

    /** Block item of the n-fold moss stone. */
    public static DeferredItem<BlockItem> mossStone(int fold) {
        return MOSS_STONE_ITEMS.get(ModBlocks.mossStone(fold));
    }

    private static DeferredItem<Item> mossBall(String name) {
        return ITEMS.registerSimpleItem(name, new Item.Properties().stacksTo(64));
    }

    private static DeferredItem<Item> material(String name) {
        return ITEMS.registerSimpleItem(name, new Item.Properties().stacksTo(64));
    }
}
