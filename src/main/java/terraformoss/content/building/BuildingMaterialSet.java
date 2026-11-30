package terraformoss.content.building;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.world.level.material.MapColor;

/**
 * Definition of one decorative building material (Phase B1): a base block and the shapes derived from it.
 * {@code terraformoss.registry.BuildingBlocks} registers every definition the same way; datagen (models, loot,
 * tags, translations) reads the same definitions, so nothing is listed twice.
 *
 * <p>IDs: the base block is {@link #id()}; derived shapes are {@code stem + suffix} (vanilla style:
 * {@code marble_bricks} → {@code marble_brick_stairs}). The texture is always {@code block/<id>} (the pillar
 * also uses {@code block/<id>_top}); textures come from {@code tools/textures/building/}.
 *
 * <p>The names are the source for the language datagen only (en_us / ja_jp); runtime code never shows them.
 *
 * @param mapColor map colour of the base block (derived shapes copy it)
 * @param pillar   a {@code RotatedPillarBlock} (X / Y / Z); pillars have no derived shapes
 * @param shapes   always contains {@link Shape#BASE}
 */
public record BuildingMaterialSet(Category category, String id, String stem, String nameJa, String stemJa,
                                  String nameEn, String stemEn, MapColor mapColor, boolean pillar, Set<Shape> shapes) {

    /** Creative tab order (大理石 → 色付きレンガ → コルク → コンクリートタイル). */
    public enum Category {
        MARBLE, BRICKS, CORK, CONCRETE_TILES
    }

    /** Block shapes. Iteration order (EnumSet / EnumMap) is the creative tab order within one material. */
    public enum Shape {
        BASE(""), STAIRS("_stairs"), SLAB("_slab"), WALL("_wall"),
        /** Carpet-like floor sheet (コルクの薄板), vanilla {@code CarpetBlock}. */
        SHEET("_sheet");

        private final String idSuffix;

        Shape(String idSuffix) {
            this.idSuffix = idSuffix;
        }
    }

    public BuildingMaterialSet {
        shapes = Collections.unmodifiableSet(EnumSet.copyOf(shapes));
        if (!shapes.contains(Shape.BASE)) {
            throw new IllegalArgumentException("Building material without a base block: " + id);
        }
        if (pillar && shapes.size() != 1) {
            throw new IllegalArgumentException("Pillars have no derived shapes: " + id);
        }
    }

    public String blockId(Shape shape) {
        return shape == Shape.BASE ? id : stem + shape.idSuffix;
    }

    public String japaneseName(Shape shape) {
        return switch (shape) {
            case BASE -> nameJa;
            case STAIRS -> stemJa + "の階段";
            case SLAB -> stemJa + "のハーフブロック";
            case WALL -> stemJa + "の塀";
            case SHEET -> stemJa + "の薄板";
        };
    }

    public String englishName(Shape shape) {
        return switch (shape) {
            case BASE -> nameEn;
            case STAIRS -> stemEn + " Stairs";
            case SLAB -> stemEn + " Slab";
            case WALL -> stemEn + " Wall";
            case SHEET -> stemEn + " Sheet";
        };
    }
}
