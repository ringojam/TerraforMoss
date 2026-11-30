package terraformoss.content.building;

import net.minecraft.world.item.DyeColor;

/**
 * The 8 concrete tile patterns (Phase B1), each made in the 16 dye colours:
 * {@code <color>_concrete_<pattern>_tiles} (+ {@code _tile_slab}). The look of each pattern is defined in
 * {@code tools/textures/building/concrete_tiles.py} (same pattern ids, same order).
 */
public enum ConcreteTilePattern {
    LARGE("large", "大型", "Large"),
    SMALL("small", "小型", "Small"),
    RECTANGULAR("rectangular", "長方形", "Rectangular"),
    DIAGONAL("diagonal", "斜め", "Diagonal"),
    HEXAGONAL("hexagonal", "六角形", "Hexagonal"),
    BORDERED("bordered", "枠付き", "Bordered"),
    MOSAIC("mosaic", "モザイク", "Mosaic"),
    HERRINGBONE("herringbone", "ヘリンボーン", "Herringbone");

    private final String id;
    private final String nameJa;
    private final String nameEn;

    ConcreteTilePattern(String id, String nameJa, String nameEn) {
        this.id = id;
        this.nameJa = nameJa;
        this.nameEn = nameEn;
    }

    /** {@code white_concrete_large_tiles}. */
    public String blockId(DyeColor color) {
        return stem(color) + "s";
    }

    /** {@code white_concrete_large_tile} (derived shapes append {@code _slab}). */
    public String stem(DyeColor color) {
        return color.getSerializedName() + "_concrete_" + id + "_tile";
    }

    /** Pattern part of the Japanese name, e.g. 大型 (→ 白色の大型コンクリートタイル). For datagen only. */
    public String nameJa() {
        return nameJa;
    }

    /** Pattern part of the English name, e.g. Large (→ White Large Concrete Tiles). For datagen only. */
    public String nameEn() {
        return nameEn;
    }
}
