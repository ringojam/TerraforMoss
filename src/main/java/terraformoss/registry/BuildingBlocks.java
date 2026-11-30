package terraformoss.registry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import terraformoss.content.building.BuildingMaterialSet;
import terraformoss.content.building.BuildingMaterialSet.Category;
import terraformoss.content.building.BuildingMaterialSet.Shape;
import terraformoss.content.building.ConcreteTilePattern;

/**
 * Decorative building materials (Phase B1): marble, coloured bricks, cork and concrete tiles — 381 blocks.
 *
 * <p>All blocks go into the existing {@link ModBlocks#BLOCKS} / {@link ModItems#ITEMS} registers (no extra
 * DeferredRegister). Every block is a plain vanilla class (Block / RotatedPillarBlock / StairBlock / SlabBlock /
 * WallBlock / CarpetBlock): no BlockEntity, no ticking, no random ticks, no custom networking or rendering.
 * Block properties are provisional (stone-like for marble / bricks / tiles, wood-like for cork).
 */
public final class BuildingBlocks {
    /** One registered material: its definition and the block of each shape (in {@link Shape} order). */
    public record Entry(BuildingMaterialSet set, Map<Shape, DeferredBlock<? extends Block>> blocks) {
        public DeferredBlock<? extends Block> base() {
            return blocks.get(Shape.BASE);
        }
    }

    /** Second colour of the white-based checker tiles ({@code white_<color>_checker_tiles}), in tab order. */
    public static final List<DyeColor> CHECKER_COLORS = List.of(DyeColor.BLACK, DyeColor.GRAY, DyeColor.BLUE,
            DyeColor.RED, DyeColor.GREEN, DyeColor.YELLOW, DyeColor.PINK, DyeColor.BROWN);

    private static final List<Entry> ENTRIES = definitions().stream().map(BuildingBlocks::register).toList();

    /** Icon of the building materials tab. */
    public static final Entry MARBLE_BRICKS = entry("marble_bricks");

    private BuildingBlocks() {
    }

    /**
     * Loads this class, which registers all building blocks and their items. Called from the mod constructor
     * before the registers are attached to the event bus.
     */
    public static void init() {
    }

    /** All materials in creative tab order. */
    public static List<Entry> entries() {
        return ENTRIES;
    }

    public static List<Entry> entries(Category category) {
        return ENTRIES.stream().filter(entry -> entry.set().category() == category).toList();
    }

    public static Entry entry(String baseId) {
        return ENTRIES.stream().filter(entry -> entry.set().id().equals(baseId)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No building material " + baseId));
    }

    private static Entry register(BuildingMaterialSet set) {
        Map<Shape, DeferredBlock<? extends Block>> blocks = new EnumMap<>(Shape.class);
        DeferredBlock<? extends Block> base = set.pillar()
                ? ModBlocks.BLOCKS.register(set.id(), () -> new RotatedPillarBlock(properties(set)))
                : ModBlocks.BLOCKS.register(set.id(), () -> new Block(properties(set)));
        blocks.put(Shape.BASE, base);
        for (Shape shape : set.shapes()) {
            String id = set.blockId(shape);
            switch (shape) {
                case BASE -> {
                }
                case STAIRS -> blocks.put(shape, ModBlocks.BLOCKS.register(id, () -> new StairBlock(
                        base.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(base.get()))));
                case SLAB -> blocks.put(shape, ModBlocks.BLOCKS.register(id,
                        () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(base.get()))));
                // forceSolidOn: same as the vanilla walls (keeps torches / signs attachable to the post)
                case WALL -> blocks.put(shape, ModBlocks.BLOCKS.register(id,
                        () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(base.get()).forceSolidOn())));
                // Carpet-like sheet: 1/16 high, needs a block below (vanilla CarpetBlock). Provisional properties.
                case SHEET -> blocks.put(shape, ModBlocks.BLOCKS.register(id, () -> new CarpetBlock(
                        BlockBehaviour.Properties.of().mapColor(set.mapColor()).strength(0.1F).sound(SoundType.WOOD))));
            }
        }
        blocks.values().forEach(ModItems.ITEMS::registerSimpleBlockItem);
        return new Entry(set, Collections.unmodifiableMap(blocks));
    }

    /** Provisional block properties per category (no balance decided). */
    private static BlockBehaviour.Properties properties(BuildingMaterialSet set) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().mapColor(set.mapColor());
        return switch (set.category()) {
            // stone-like (calcite / stone between): pickaxe, stone sound, no fire
            case MARBLE -> properties.instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                    .strength(1.5F, 6.0F);
            // vanilla bricks
            case BRICKS -> properties.instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F);
            // close to planks (axe, wood sound); not flammable (no fire behaviour was asked for)
            case CORK -> properties.instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(SoundType.WOOD);
            // vanilla concrete
            case CONCRETE_TILES -> properties.instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                    .strength(1.8F);
        };
    }

    // ---- Definitions (creative tab order) ----------------------------------------------------------------

    private static List<BuildingMaterialSet> definitions() {
        List<BuildingMaterialSet> list = new ArrayList<>();
        Shape[] wallSet = {Shape.STAIRS, Shape.SLAB, Shape.WALL};
        Shape[] sheetSet = {Shape.STAIRS, Shape.SLAB, Shape.SHEET};

        // 大理石 (21)
        list.add(of(Category.MARBLE, "marble", "marble", "大理石", "大理石", "Marble", "Marble",
                MapColor.QUARTZ, wallSet));
        list.add(of(Category.MARBLE, "polished_marble", "polished_marble", "磨かれた大理石", "磨かれた大理石",
                "Polished Marble", "Polished Marble", MapColor.QUARTZ, wallSet));
        list.add(of(Category.MARBLE, "marble_bricks", "marble_brick", "大理石レンガ", "大理石レンガ",
                "Marble Bricks", "Marble Brick", MapColor.QUARTZ, wallSet));
        list.add(of(Category.MARBLE, "marble_tiles", "marble_tile", "大理石タイル", "大理石タイル",
                "Marble Tiles", "Marble Tile", MapColor.QUARTZ, wallSet));
        list.add(new BuildingMaterialSet(Category.MARBLE, "marble_pillar", "marble_pillar", "大理石の柱", "大理石の柱",
                "Marble Pillar", "Marble Pillar", MapColor.QUARTZ, true, EnumSet.of(Shape.BASE)));
        list.add(of(Category.MARBLE, "chiseled_marble", "chiseled_marble", "模様入り大理石", "模様入り大理石",
                "Chiseled Marble", "Chiseled Marble", MapColor.QUARTZ));
        list.add(of(Category.MARBLE, "smooth_marble", "smooth_marble", "滑らかな大理石", "滑らかな大理石",
                "Smooth Marble", "Smooth Marble", MapColor.QUARTZ, Shape.STAIRS, Shape.SLAB));

        // 色付きレンガ (16 x 4 = 64)
        for (DyeColor color : DyeColor.values()) {
            String c = color.getSerializedName();
            list.add(of(Category.BRICKS, c + "_bricks", c + "_brick", japanese(color) + "のレンガ",
                    japanese(color) + "のレンガ", english(color) + " Bricks", english(color) + " Brick",
                    color.getMapColor(), wallSet));
        }

        // コルク (6 x 4 = 24)
        list.add(of(Category.CORK, "cork_block", "cork", "コルクブロック", "コルク", "Cork Block", "Cork",
                MapColor.DIRT, sheetSet));
        list.add(of(Category.CORK, "compressed_cork", "compressed_cork", "圧縮コルク", "圧縮コルク",
                "Compressed Cork", "Compressed Cork", MapColor.COLOR_BROWN, sheetSet));
        list.add(of(Category.CORK, "cork_planks", "cork_plank", "コルク板材", "コルク板材", "Cork Planks",
                "Cork Plank", MapColor.DIRT, sheetSet));
        list.add(of(Category.CORK, "cork_tiles", "cork_tile", "コルクタイル", "コルクタイル", "Cork Tiles",
                "Cork Tile", MapColor.DIRT, sheetSet));
        list.add(of(Category.CORK, "white_cork", "white_cork", "白色コルク", "白色コルク", "White Cork",
                "White Cork", MapColor.TERRACOTTA_WHITE, sheetSet));
        list.add(of(Category.CORK, "black_cork", "black_cork", "黒色コルク", "黒色コルク", "Black Cork",
                "Black Cork", MapColor.COLOR_BLACK, sheetSet));

        // コンクリートタイル (8 patterns x 16 colours x 2 = 256, + 8 checker x 2 = 16)
        for (ConcreteTilePattern pattern : ConcreteTilePattern.values()) {
            for (DyeColor color : DyeColor.values()) {
                String ja = japanese(color) + "の" + pattern.nameJa() + "コンクリートタイル";
                String en = english(color) + " " + pattern.nameEn() + " Concrete Tile";
                list.add(of(Category.CONCRETE_TILES, pattern.blockId(color), pattern.stem(color), ja, ja,
                        en + "s", en, color.getMapColor(), Shape.SLAB));
            }
        }
        for (DyeColor color : CHECKER_COLORS) {
            String stem = "white_" + color.getSerializedName() + "_checker_tile";
            String ja = "白色と" + japanese(color) + "の市松模様タイル";
            String en = "White and " + english(color) + " Checker Tile";
            list.add(of(Category.CONCRETE_TILES, stem + "s", stem, ja, ja, en + "s", en, color.getMapColor(),
                    Shape.SLAB));
        }
        return list;
    }

    private static BuildingMaterialSet of(Category category, String id, String stem, String nameJa, String stemJa,
                                          String nameEn, String stemEn, MapColor mapColor, Shape... derived) {
        EnumSet<Shape> shapes = EnumSet.of(Shape.BASE);
        shapes.addAll(Arrays.asList(derived));
        return new BuildingMaterialSet(category, id, stem, nameJa, stemJa, nameEn, stemEn, mapColor, false, shapes);
    }

    /** Japanese dye colour names as used by vanilla (白色, 橙色, ...). For the language datagen only. */
    private static String japanese(DyeColor color) {
        return switch (color) {
            case WHITE -> "白色";
            case ORANGE -> "橙色";
            case MAGENTA -> "赤紫色";
            case LIGHT_BLUE -> "空色";
            case YELLOW -> "黄色";
            case LIME -> "黄緑色";
            case PINK -> "桃色";
            case GRAY -> "灰色";
            case LIGHT_GRAY -> "薄灰色";
            case CYAN -> "青緑色";
            case PURPLE -> "紫色";
            case BLUE -> "青色";
            case BROWN -> "茶色";
            case GREEN -> "緑色";
            case RED -> "赤色";
            case BLACK -> "黒色";
        };
    }

    /** light_blue → Light Blue. */
    private static String english(DyeColor color) {
        return Arrays.stream(color.getSerializedName().split("_"))
                .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1))
                .collect(Collectors.joining(" "));
    }
}
