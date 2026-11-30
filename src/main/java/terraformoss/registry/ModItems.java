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

    /** Creative tab / iteration order. */
    public static final List<DeferredItem<Item>> MATERIALS =
            List.of(MOSS_DUST, MOSS_PLATE, MOSS_PLATE_2, MOSS_PLATE_3, MOSS_GEAR, MOSS_ROD);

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
