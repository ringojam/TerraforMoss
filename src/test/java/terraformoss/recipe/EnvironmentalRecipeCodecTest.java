package terraformoss.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import terraformoss.Terraformoss;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.registry.ModBlocks;

/** Environmental transformation recipes (Phase 6): JSON / network codecs, validation, duplicates, generated data. */
class EnvironmentalRecipeCodecTest {
    private static final String VALID = """
            {"input": "terraformoss:mossy_clay", "result": "terraformoss:altered_mossy_clay",
             "environment": {"min_temperature": "hot", "min_humidity": "humid"}, "chance": 1.0}""";

    private static final EnvironmentCondition HOT_HUMID = new EnvironmentCondition(Optional.of(TemperatureLevel.HOT),
            Optional.empty(), Optional.of(HumidityLevel.HUMID), Optional.empty());

    private static DataResult<EnvironmentalRecipe> parse(String json) {
        return EnvironmentalRecipe.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    @Test
    void parsesTheSpecExample() {
        EnvironmentalRecipe recipe = parse(VALID).getOrThrow();
        assertSame(ModBlocks.MOSSY_CLAY.get(), recipe.input());
        assertSame(ModBlocks.ALTERED_MOSSY_CLAY.get(), recipe.result());
        assertEquals(HOT_HUMID, recipe.environment());
        assertEquals(1.0F, recipe.chance());
    }

    @Test
    void jsonAndStreamRoundTrip() {
        EnvironmentalRecipe recipe = new EnvironmentalRecipe(ModBlocks.MOSS_ATTACHED_DIRT.get(), ModBlocks.LEAF_MOLD.get(),
                new EnvironmentCondition(Optional.empty(), Optional.of(TemperatureLevel.COLD),
                        Optional.of(HumidityLevel.HUMID), Optional.of(HumidityLevel.SATURATED)), 0.25F);
        var json = EnvironmentalRecipe.CODEC.codec().encodeStart(JsonOps.INSTANCE, recipe).getOrThrow();
        assertTrue(json.toString().contains("\"input\":\"terraformoss:moss_attached_dirt\""), json.toString());
        assertTrue(json.toString().contains("\"max_temperature\":\"cold\""), json.toString());
        assertEquals(recipe, EnvironmentalRecipe.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow());

        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY), ConnectionType.NEOFORGE);
        EnvironmentalRecipe.STREAM_CODEC.encode(buffer, recipe);
        assertEquals(recipe, EnvironmentalRecipe.STREAM_CODEC.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "terraformoss:altered_mossy_clay|terraformoss:no_such_block",          // unknown result
            "terraformoss:mossy_clay\"|terraformoss:no_such_block\"",              // unknown input
            "terraformoss:altered_mossy_clay|minecraft:air",                        // air result
            "terraformoss:mossy_clay\"|minecraft:air\"",                            // air input
            "terraformoss:mossy_clay\"|minecraft:dirt\"",                           // input cannot random-tick transform
            "terraformoss:altered_mossy_clay|terraformoss:mossy_clay",              // input == result
            "\"chance\": 1.0|\"chance\": 0",
            "\"chance\": 1.0|\"chance\": -0.5",
            "\"chance\": 1.0|\"chance\": 1.5",
            "\"chance\": 1.0|\"chance\": \"often\"",
            ", \"chance\": 1.0|",                                                     // chance is required
            "\"min_humidity\": \"humid\"|\"min_humidity\": \"wet\"",                // unknown level
            "\"min_temperature\": \"hot\"|\"min_temperature\": \"hot\", \"max_temperature\": \"cool\"", // min > max
            "{\"min_temperature\": \"hot\", \"min_humidity\": \"humid\"}|{}",       // no bound at all
            "\"environment\": {\"min_temperature\": \"hot\", \"min_humidity\": \"humid\"}, |", // environment required
    })
    void rejectsInvalidRecipes(String replacement) {
        String[] parts = replacement.split("\\|", -1);
        String json = VALID.replace(parts[0], parts[1]);
        assertTrue(!json.equals(VALID), "test case does not change the JSON: " + replacement);
        assertTrue(parse(json).isError(), () -> "should be rejected: " + json);
    }

    @Test
    void duplicateInputsAreDisabledNotChosen() {
        Block clay = ModBlocks.MOSSY_CLAY.get();
        Block dirt = ModBlocks.MOSS_ATTACHED_DIRT.get();
        var a = holder("a", new EnvironmentalRecipe(clay, ModBlocks.ALTERED_MOSSY_CLAY.get(), HOT_HUMID, 1.0F));
        var b = holder("b", new EnvironmentalRecipe(clay, ModBlocks.LEAF_MOLD.get(), HOT_HUMID, 0.5F));
        var c = holder("c", new EnvironmentalRecipe(dirt, ModBlocks.LEAF_MOLD.get(), HOT_HUMID, 1.0F));
        Map<Block, RecipeHolder<EnvironmentalRecipe>> index = EnvironmentalRecipes.byInput(List.of(a, b, c), false);
        assertEquals(Map.of(dirt, c), index, "mossy clay has two recipes → neither applies; dirt keeps its recipe");
    }

    @Test
    void generatedRecipesMatchTheSpec() throws IOException {
        Path dir = Path.of(System.getProperty("terraformoss.generatedResources", "src/generated/resources"))
                .resolve("data/terraformoss/recipe/environmental_transformation");
        EnvironmentalRecipe clay = parse(Files.readString(dir.resolve("mossy_clay.json"), StandardCharsets.UTF_8))
                .getOrThrow();
        assertEquals(parse(VALID).getOrThrow(), clay);
        EnvironmentalRecipe dirt = parse(Files.readString(dir.resolve("moss_attached_dirt.json"),
                StandardCharsets.UTF_8)).getOrThrow();
        assertEquals(new EnvironmentalRecipe(ModBlocks.MOSS_ATTACHED_DIRT.get(), ModBlocks.LEAF_MOLD.get(),
                new EnvironmentCondition(Optional.empty(), Optional.of(TemperatureLevel.COLD),
                        Optional.of(HumidityLevel.HUMID), Optional.empty()), 1.0F), dirt);
    }

    private static RecipeHolder<EnvironmentalRecipe> holder(String name, EnvironmentalRecipe recipe) {
        return new RecipeHolder<>(Terraformoss.id("test/" + name), recipe);
    }
}
