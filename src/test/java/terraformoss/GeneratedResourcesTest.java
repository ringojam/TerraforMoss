package terraformoss;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import org.junit.jupiter.api.Test;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;

/**
 * Checks that {@code runData} output covers every registered item/block. Fails if datagen was not re-run
 * after adding content. The directory is passed by build.gradle as a system property.
 */
class GeneratedResourcesTest {
    private static final Path GENERATED = Path.of(System.getProperty("terraformoss.generatedResources",
            "src/generated/resources"));
    private static final Path ASSETS = GENERATED.resolve("assets/terraformoss");
    private static final Path DATA = GENERATED.resolve("data/terraformoss");

    @Test
    void everyItemHasModelAndBothTranslations() throws IOException {
        JsonObject en = lang("en_us");
        JsonObject ja = lang("ja_jp");
        for (var holder : ModItems.ITEMS.getEntries()) {
            String path = holder.getId().getPath();
            assertTrue(Files.isRegularFile(ASSETS.resolve("models/item/" + path + ".json")), "item model: " + path);
            String key = holder.get().getDescriptionId();
            assertTrue(en.has(key), "en_us: " + key);
            assertTrue(ja.has(key), "ja_jp: " + key);
        }
    }

    @Test
    void everyBlockHasBlockstateAndLootTable() {
        for (var holder : ModBlocks.BLOCKS.getEntries()) {
            String path = holder.getId().getPath();
            assertTrue(Files.isRegularFile(ASSETS.resolve("blockstates/" + path + ".json")), "blockstate: " + path);
            assertTrue(Files.isRegularFile(DATA.resolve("loot_table/blocks/" + path + ".json")), "loot: " + path);
            assertTrue(BuiltInRegistries.ITEM.get(holder.getId()) instanceof BlockItem, "block item: " + path);
        }
    }

    @Test
    void mossStoneRecipesExistForEveryFold() throws IOException {
        for (int fold = 2; fold <= 16; fold++) {
            String expectedIngredient = fold == 2 ? "minecraft:moss_block" : "terraformoss:moss_stone_" + (fold - 1);
            String json = Files.readString(DATA.resolve("recipe/moss_stone_" + fold + ".json"), StandardCharsets.UTF_8);
            assertTrue(json.contains("\"" + expectedIngredient + "\""), "ingredient of moss_stone_" + fold);
            assertTrue(json.contains("\"terraformoss:moss_stone_" + fold + "\""), "result of moss_stone_" + fold);
        }
    }

    @Test
    void netherIndustrialMossOreIsGuardedByPiglins() throws IOException {
        String json = Files.readString(GENERATED.resolve("data/minecraft/tags/block/guarded_by_piglins.json"));
        assertTrue(json.contains("\"terraformoss:nether_industrial_moss_ore\""));
    }

    @Test
    void worldgenResourcesExist() {
        for (String name : new String[] {"moss_ore", "dense_moss_ore", "industrial_moss_ore_small",
                "industrial_moss_ore_medium", "industrial_moss_ore_large", "industrial_moss_ore_buried",
                "nether_industrial_moss_ore"}) {
            assertTrue(Files.isRegularFile(DATA.resolve("worldgen/configured_feature/" + name + ".json")), name);
            assertTrue(Files.isRegularFile(DATA.resolve("worldgen/placed_feature/" + name + ".json")), name);
        }
        for (String name : new String[] {"add_moss_ore", "add_dense_moss_ore", "add_industrial_moss_ore",
                "add_nether_industrial_moss_ore"}) {
            assertTrue(Files.isRegularFile(DATA.resolve("neoforge/biome_modifier/" + name + ".json")), name);
        }
    }

    private static JsonObject lang(String locale) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve("lang/" + locale + ".json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }
}
