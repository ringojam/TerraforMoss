package terraformoss.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.registry.ModItems;

/** Drying and cutting recipes (Phase 7): JSON / network codecs and validation. */
class StationRecipeCodecTest {
    private static final String DRYING = """
            {"ingredient": {"item": "terraformoss:moss_fiber"},
             "result": {"id": "terraformoss:dried_moss_fiber", "count": 1},
             "environment": {"min_temperature": "hot", "max_humidity": "dry"}, "chance": 1.0}""";

    private static final String CUTTING = """
            {"ingredient": {"item": "terraformoss:moss_ball"}, "tool": {"tag": "terraformoss:knives"},
             "result": {"id": "terraformoss:moss_fiber", "count": 2}, "tool_damage": 1}""";

    private static <T> DataResult<T> parse(MapCodec<T> codec, String json) {
        return codec.codec().parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    private static RegistryFriendlyByteBuf buffer() {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(),
                RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY), ConnectionType.NEOFORGE);
    }

    @Test
    void dryingParsesAndRoundTrips() {
        DryingRecipe recipe = parse(DryingRecipe.CODEC, DRYING).getOrThrow();
        assertTrue(recipe.ingredient().test(new ItemStack(ModItems.MOSS_FIBER.get())));
        assertTrue(ItemStack.matches(new ItemStack(ModItems.DRIED_MOSS_FIBER.get()), recipe.result()));
        assertEquals(new EnvironmentCondition(Optional.of(TemperatureLevel.HOT), Optional.empty(), Optional.empty(),
                Optional.of(HumidityLevel.DRY)), recipe.environment());
        assertEquals(1.0F, recipe.chance());

        var json = DryingRecipe.CODEC.codec().encodeStart(JsonOps.INSTANCE, recipe).getOrThrow();
        DryingRecipe again = DryingRecipe.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(recipe.environment(), again.environment());
        assertTrue(ItemStack.matches(recipe.result(), again.result()));

        RegistryFriendlyByteBuf buffer = buffer();
        DryingRecipe.STREAM_CODEC.encode(buffer, recipe);
        DryingRecipe synced = DryingRecipe.STREAM_CODEC.decode(buffer);
        assertTrue(synced.ingredient().test(new ItemStack(ModItems.MOSS_FIBER.get())));
        assertFalse(synced.ingredient().test(new ItemStack(Items.DIRT)));
        assertTrue(ItemStack.matches(recipe.result(), synced.result()));
        assertEquals(recipe.environment(), synced.environment());
        assertEquals(recipe.chance(), synced.chance());
        assertEquals(0, buffer.readableBytes());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "\"chance\": 1.0|\"chance\": 0",
            "\"chance\": 1.0|\"chance\": 1.5",
            ", \"chance\": 1.0|",                                                    // chance required
            "{\"min_temperature\": \"hot\", \"max_humidity\": \"dry\"}|{}",          // no bound
            "\"max_humidity\": \"dry\"|\"max_humidity\": \"wet\"",                   // unknown level
            "\"min_temperature\": \"hot\"|\"min_temperature\": \"hot\", \"max_temperature\": \"cold\"", // min > max
            "\"count\": 1|\"count\": 0",
            "terraformoss:dried_moss_fiber|terraformoss:no_such_item",
            "{\"item\": \"terraformoss:moss_fiber\"}|[]",                              // empty ingredient
    })
    void dryingRejectsInvalid(String replacement) {
        assertRejected(DryingRecipe.CODEC, DRYING, replacement);
    }

    @Test
    void cuttingParsesAndRoundTrips() {
        CuttingRecipe recipe = parse(CuttingRecipe.CODEC, CUTTING).getOrThrow();
        assertTrue(recipe.ingredient().test(new ItemStack(ModItems.MOSS_BALL.get())));
        assertEquals(2, recipe.result().getCount());
        assertEquals(1, recipe.toolDamage());
        var json = CuttingRecipe.CODEC.codec().encodeStart(JsonOps.INSTANCE, recipe).getOrThrow().toString();
        assertTrue(json.contains("\"tag\":\"terraformoss:knives\""), json);

        // default tool damage, a single item as the tool
        CuttingRecipe byItem = parse(CuttingRecipe.CODEC, CUTTING.replace(", \"tool_damage\": 1", "")
                .replace("{\"tag\": \"terraformoss:knives\"}", "{\"item\": \"minecraft:shears\"}")).getOrThrow();
        assertEquals(CuttingRecipe.DEFAULT_TOOL_DAMAGE, byItem.toolDamage());
        assertTrue(byItem.tool().test(new ItemStack(Items.SHEARS)));
        assertFalse(byItem.tool().test(new ItemStack(ModItems.KNIFE.get())));
        assertTrue(byItem.matches(new CuttingRecipe.Input(new ItemStack(ModItems.MOSS_BALL.get()),
                new ItemStack(Items.SHEARS)), null));
        assertFalse(byItem.matches(new CuttingRecipe.Input(new ItemStack(Items.DIRT), new ItemStack(Items.SHEARS)), null));

        RegistryFriendlyByteBuf buffer = buffer();
        CuttingRecipe zero = new CuttingRecipe(Ingredient.of(ModItems.MOSS_BALL.get()), Ingredient.of(Items.SHEARS),
                new ItemStack(ModItems.MOSS_FIBER.get(), 2), 0);
        CuttingRecipe.STREAM_CODEC.encode(buffer, zero);
        CuttingRecipe synced = CuttingRecipe.STREAM_CODEC.decode(buffer);
        assertTrue(synced.tool().test(new ItemStack(Items.SHEARS)));
        assertTrue(synced.ingredient().test(new ItemStack(ModItems.MOSS_BALL.get())));
        assertTrue(ItemStack.matches(zero.result(), synced.result()));
        assertEquals(0, synced.toolDamage());
        assertEquals(0, buffer.readableBytes());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "\"tool_damage\": 1|\"tool_damage\": -1",
            "\"tool\": {\"tag\": \"terraformoss:knives\"},|",                       // tool required
            "{\"tag\": \"terraformoss:knives\"}|[]",                                  // empty tool
            "\"count\": 2|\"count\": 0",
            "\"count\": 2|\"count\": 65",
            "terraformoss:moss_fiber|minecraft:air",
            "{\"item\": \"terraformoss:moss_ball\"}|{\"item\": \"terraformoss:no_such_item\"}",
    })
    void cuttingRejectsInvalid(String replacement) {
        assertRejected(CuttingRecipe.CODEC, CUTTING, replacement);
    }

    private static <T> void assertRejected(MapCodec<T> codec, String valid, String replacement) {
        String[] parts = replacement.split("\\|", -1);
        String json = valid.replace(parts[0], parts[1]);
        assertFalse(json.equals(valid), "test case does not change the JSON: " + replacement);
        assertTrue(parse(codec, json).isError(), () -> "should be rejected: " + json);
    }
}
