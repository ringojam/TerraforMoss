package terraformoss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import org.junit.jupiter.api.Test;
import terraformoss.content.building.BuildingMaterialSet.Category;
import terraformoss.content.building.BuildingMaterialSet.Shape;
import terraformoss.registry.BuildingBlocks;
import terraformoss.registry.ModItems;

/** Phase B1 building materials: counts, IDs, block classes and texture references of the generated models. */
class BuildingBlocksTest {
    private static final Path GENERATED = Path.of(System.getProperty("terraformoss.generatedResources",
            "src/generated/resources"));
    /** src/main/resources next to src/generated/resources (textures are hand-made / script-made, not datagen). */
    private static final Path TEXTURES = GENERATED.resolve("../../main/resources/assets/terraformoss/textures")
            .normalize();

    @Test
    void blockCountsPerSeries() {
        assertEquals(21, count(Category.MARBLE));
        assertEquals(64, count(Category.BRICKS));
        assertEquals(24, count(Category.CORK));
        assertEquals(272, count(Category.CONCRETE_TILES));
        assertEquals(381, allIds().size());
    }

    @Test
    void idsAreUniqueAndRegisteredWithBlockItems() {
        List<String> ids = allIds();
        assertEquals(ids.size(), new HashSet<>(ids).size(), "duplicate building block id");
        BuildingBlocks.entries().forEach(entry -> entry.blocks().forEach((shape, holder) -> {
            String id = entry.set().blockId(shape);
            assertEquals(Terraformoss.id(id), BuiltInRegistries.BLOCK.getKey(holder.get()), id);
            assertTrue(BuiltInRegistries.ITEM.get(Terraformoss.id(id)) instanceof BlockItem item
                    && item.getBlock() == holder.get(), "block item: " + id);
            assertTrue(ModItems.ITEMS.getEntries().stream().anyMatch(i -> i.getId().equals(Terraformoss.id(id))));
        }));
    }

    @Test
    void namingFollowsVanillaConventions() {
        Set<String> ids = new HashSet<>(allIds());
        for (String id : List.of("marble", "marble_stairs", "marble_slab", "marble_wall", "polished_marble_wall",
                "marble_bricks", "marble_brick_stairs", "marble_tiles", "marble_tile_wall", "marble_pillar",
                "chiseled_marble", "smooth_marble_slab", "white_bricks", "white_brick_stairs", "white_brick_slab",
                "white_brick_wall", "light_gray_brick_wall", "cork_block", "cork_stairs", "cork_slab", "cork_sheet",
                "cork_plank_sheet", "cork_tile_stairs", "black_cork_sheet", "white_concrete_large_tiles",
                "white_concrete_large_tile_slab", "black_concrete_herringbone_tiles",
                "light_blue_concrete_hexagonal_tile_slab", "white_black_checker_tiles",
                "white_brown_checker_tile_slab")) {
            assertTrue(ids.contains(id), id);
        }
        assertFalse(ids.contains("smooth_marble_wall"));
        assertFalse(ids.contains("chiseled_marble_stairs"));
        assertFalse(ids.contains("white_concrete_large_tile_stairs"));
    }

    @Test
    void shapesUseVanillaBlockClassesWithoutTicking() {
        BuildingBlocks.entries().forEach(entry -> entry.blocks().forEach((shape, holder) -> {
            Block block = holder.get();
            Class<?> expected = switch (shape) {
                case BASE -> entry.set().pillar() ? RotatedPillarBlock.class : Block.class;
                case STAIRS -> StairBlock.class;
                case SLAB -> SlabBlock.class;
                case WALL -> WallBlock.class;
                case SHEET -> CarpetBlock.class;
            };
            assertInstanceOf(expected, block, entry.set().blockId(shape));
            if (shape == Shape.BASE && !entry.set().pillar()) {
                assertEquals(Block.class, block.getClass(), "plain block: " + entry.set().id());
            }
            assertFalse(block instanceof EntityBlock, "no block entity: " + entry.set().blockId(shape));
            block.getStateDefinition().getPossibleStates()
                    .forEach(state -> assertFalse(state.isRandomlyTicking(), "random tick: " + state));
        }));
        assertTrue(BuildingBlocks.entry("marble_pillar").set().pillar());
    }

    /** Every texture a generated block / item model points to (terraformoss namespace) exists as a PNG. */
    @Test
    void modelTexturesExist() throws IOException {
        Pattern reference = Pattern.compile("\"terraformoss:((?:block|item)/[a-z0-9_/]+)\"");
        List<String> missing = new ArrayList<>();
        int checked = 0;
        for (String folder : List.of("block", "item")) {
            try (Stream<Path> files = Files.list(GENERATED.resolve("assets/terraformoss/models/" + folder))) {
                for (Path file : files.toList()) {
                    Matcher m = reference.matcher(Files.readString(file));
                    while (m.find()) {
                        String path = m.group(1);
                        boolean isModel = Files.isRegularFile(GENERATED.resolve("assets/terraformoss/models/" + path
                                + ".json"));
                        if (!isModel && !Files.isRegularFile(TEXTURES.resolve(path + ".png"))) {
                            missing.add(file.getFileName() + " -> " + path);
                        }
                        checked++;
                    }
                }
            }
        }
        assertTrue(checked > 381, "texture references found: " + checked);
        assertTrue(missing.isEmpty(), "missing textures: " + missing);
        // every base material has its own texture (+ the pillar end)
        for (BuildingBlocks.Entry entry : BuildingBlocks.entries()) {
            assertTrue(Files.isRegularFile(TEXTURES.resolve("block/" + entry.set().id() + ".png")), entry.set().id());
        }
        assertTrue(Files.isRegularFile(TEXTURES.resolve("block/marble_pillar_top.png")));
    }

    @Test
    void slabLootDropsTwoForADoubleSlab() throws IOException {
        for (BuildingBlocks.Entry entry : BuildingBlocks.entries()) {
            if (!entry.blocks().containsKey(Shape.SLAB)) {
                continue;
            }
            String id = entry.set().blockId(Shape.SLAB);
            String json = Files.readString(GENERATED.resolve("data/terraformoss/loot_table/blocks/" + id + ".json"));
            assertTrue(json.contains("\"type\": \"double\"") && json.contains("\"count\": 2.0"), id);
        }
    }

    private static long count(Category category) {
        return BuildingBlocks.entries(category).stream().mapToLong(entry -> entry.blocks().size()).sum();
    }

    private static List<String> allIds() {
        List<String> ids = new ArrayList<>();
        BuildingBlocks.entries().forEach(entry -> entry.blocks().keySet()
                .forEach(shape -> ids.add(entry.set().blockId(shape))));
        return ids;
    }
}
