package terraformoss.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import terraformoss.registry.ModItems;

/** Recipe JSON format, validation, WU → μMoE migration and the generated recipe data (spec 6 / 7). */
class ProcessingRecipeCodecTest {
    private static final String VALID = """
            {"ingredient": {"item": "terraformoss:moss_ball"}, "input_count": 1,
             "result": {"id": "terraformoss:moss_plate", "count": 1}, "required_moe": 32}""";

    private static DataResult<ProcessingRecipe> parse(ProcessingKind kind, String json) {
        return new ProcessingRecipe.Serializer(kind).codec().codec().parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    @Test
    void parsesValidRecipeAsTheSerializersKind() {
        for (ProcessingKind kind : ProcessingKind.values()) {
            ProcessingRecipe recipe = parse(kind, VALID).getOrThrow();
            assertSame(kind, recipe.kind());
            assertEquals(32, recipe.requiredMoe());
            assertEquals(1, recipe.inputCount());
            assertTrue(recipe.result().is(ModItems.MOSS_PLATE.get()));
        }
    }

    @Test
    void legacyRequiredWorkIsReadAsMicroMoe() {
        String legacy = VALID.replace("\"required_moe\": 32", "\"required_work\": 32");
        assertEquals(32, parse(ProcessingKind.PRESSING, legacy).getOrThrow().requiredMoe());
    }

    @Test
    void encodesRequiredMoeOnly() {
        ProcessingRecipe recipe = parse(ProcessingKind.PRESSING, VALID.replace("required_moe", "required_work")).getOrThrow();
        String json = new ProcessingRecipe.Serializer(ProcessingKind.PRESSING).codec().codec()
                .encodeStart(JsonOps.INSTANCE, recipe).getOrThrow().toString();
        assertTrue(json.contains("\"required_moe\":32") && !json.contains("required_work"), json);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "\"input_count\": 1|\"input_count\": 0",
            "\"count\": 1}|\"count\": 0}",
            "\"count\": 1}|\"count\": 65}",
            "\"required_moe\": 32|\"required_moe\": 0",
            "\"required_moe\": 32|\"required_work\": -1",
            "\"required_moe\": 32|\"required_moe\": 32, \"required_work\": 32",
            "\"required_moe\": 32|\"unused\": 32",
            "terraformoss:moss_plate|terraformoss:no_such_item",
            "terraformoss:moss_plate|minecraft:air",
            "{\"item\": \"terraformoss:moss_ball\"}|[]",
    })
    void rejectsInvalidRecipe(String replacement) {
        String[] parts = replacement.split("\\|");
        String json = VALID.replace(parts[0], parts[1]);
        assertTrue(parse(ProcessingKind.PRESSING, json).isError(), () -> "should be rejected: " + json);
    }

    /** The datagen output must match the provisional recipe table of the Phase 3 spec. */
    @ParameterizedTest
    @CsvSource({
            "pressing, moss_plate,                terraformoss:moss_ball,    1, terraformoss:moss_plate,   1, 32",
            "pressing, moss_plate_2,              terraformoss:moss_stone_2, 1, terraformoss:moss_plate_2, 1, 512",
            "pressing, moss_plate_3,              terraformoss:moss_stone_3, 1, terraformoss:moss_plate_3, 1, 2048",
            "grinding, moss_dust,                 terraformoss:moss_ball,    1, terraformoss:moss_dust,    1, 8",
            "grinding, moss_dust_from_moss_block, minecraft:moss_block,      1, terraformoss:moss_dust,    4, 32",
            "forming,  moss_gear,                 terraformoss:moss_plate,   1, terraformoss:moss_gear,    1, 32",
            "forming,  moss_rod,                  terraformoss:moss_dust,    2, terraformoss:moss_rod,     1, 32",
    })
    void generatedRecipesMatchTheSpec(String kindName, String file, String input, int inputCount,
                                      String result, int resultCount, long requiredMoe) throws IOException {
        Path generated = Path.of(System.getProperty("terraformoss.generatedResources", "src/generated/resources"));
        String json = Files.readString(generated.resolve("data/terraformoss/recipe/" + kindName + "/" + file + ".json"),
                StandardCharsets.UTF_8);
        assertTrue(json.contains("\"type\": \"terraformoss:" + kindName + "\""), json);
        ProcessingKind kind = ProcessingKind.valueOf(kindName.toUpperCase(Locale.ROOT));
        ProcessingRecipe recipe = parse(kind, json).getOrThrow();
        assertTrue(recipe.ingredient().test(BuiltInRegistries.ITEM.get(ResourceLocation.parse(input))
                .getDefaultInstance()), "input " + input);
        assertEquals(inputCount, recipe.inputCount());
        assertEquals(result, BuiltInRegistries.ITEM.getKey(recipe.result().getItem()).toString());
        assertEquals(resultCount, recipe.result().getCount());
        assertEquals(requiredMoe, recipe.requiredMoe());
    }
}
