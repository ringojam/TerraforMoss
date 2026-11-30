package terraformoss.core.environment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import terraformoss.core.environment.EnvironmentCalculator.Builder;
import terraformoss.core.environment.EnvironmentCalculator.EnvironmentBreakdown;

/** Pure environment calculation in levels (Phase 5, level revision). */
class EnvironmentCalculatorTest {
    private static Builder normal() {
        return new Builder(TemperatureLevel.NORMAL, HumidityLevel.NORMAL);
    }

    @Test
    void levelsHaveExplicitValuesAndIds() {
        assertEquals(-3, TemperatureLevel.FREEZING.value());
        assertEquals(0, TemperatureLevel.NORMAL.value());
        assertEquals(3, TemperatureLevel.SCORCHING.value());
        assertEquals(-2, HumidityLevel.ARID.value());
        assertEquals(2, HumidityLevel.SATURATED.value());
        for (TemperatureLevel level : TemperatureLevel.values()) {
            assertEquals(level, TemperatureLevel.of(level.value()));
            assertEquals(level, TemperatureLevel.byId(level.id()));
        }
        for (HumidityLevel level : HumidityLevel.values()) {
            assertEquals(level, HumidityLevel.of(level.value()));
            assertEquals(level, HumidityLevel.byId(level.id()));
        }
        assertEquals(TemperatureLevel.SCORCHING, TemperatureLevel.of(9)); // clamped
        assertEquals(HumidityLevel.ARID, HumidityLevel.of(-9));
        assertNull(TemperatureLevel.byId("mild"));
    }

    @Test
    void biomeClimateToLevels() {
        assertEquals(TemperatureLevel.FREEZING, EnvironmentCalculator.temperatureOf(-0.7F)); // frozen peaks
        assertEquals(TemperatureLevel.COLD, EnvironmentCalculator.temperatureOf(0.0F));      // snowy plains
        assertEquals(TemperatureLevel.COOL, EnvironmentCalculator.temperatureOf(0.25F));     // taiga
        assertEquals(TemperatureLevel.NORMAL, EnvironmentCalculator.temperatureOf(0.8F));    // plains
        assertEquals(TemperatureLevel.WARM, EnvironmentCalculator.temperatureOf(0.95F));     // jungle
        assertEquals(TemperatureLevel.HOT, EnvironmentCalculator.temperatureOf(2.0F));       // desert
        assertEquals(TemperatureLevel.SCORCHING, EnvironmentCalculator.temperatureOf(3.0F));
        assertEquals(HumidityLevel.ARID, EnvironmentCalculator.humidityOf(0.0F));            // desert
        assertEquals(HumidityLevel.DRY, EnvironmentCalculator.humidityOf(0.3F));
        assertEquals(HumidityLevel.NORMAL, EnvironmentCalculator.humidityOf(0.4F));          // plains
        assertEquals(HumidityLevel.HUMID, EnvironmentCalculator.humidityOf(0.8F));           // forest
        assertEquals(HumidityLevel.SATURATED, EnvironmentCalculator.humidityOf(0.9F));       // jungle
    }

    @Test
    void attenuationLosesOneStepPerBlock() {
        assertEquals(3, EnvironmentCalculator.attenuate(3, 1));
        assertEquals(2, EnvironmentCalculator.attenuate(3, 2));
        assertEquals(1, EnvironmentCalculator.attenuate(3, 3));
        assertEquals(0, EnvironmentCalculator.attenuate(3, 4));  // outside the range
        assertEquals(-1, EnvironmentCalculator.attenuate(-2, 2));
        assertEquals(0, EnvironmentCalculator.attenuate(-1, 2)); // never crosses zero
        assertEquals(0, EnvironmentCalculator.attenuate(2, 3));
    }

    @Test
    void limitStopsAtTheSourceLimitAndNeverReverses() {
        assertEquals(2, EnvironmentCalculator.limit(2, 0, 2));   // normal + 2 up to hot: ok
        assertEquals(1, EnvironmentCalculator.limit(2, 1, 2));   // warm + 2 → capped at hot
        assertEquals(0, EnvironmentCalculator.limit(2, 2, 2));   // already hot
        assertEquals(0, EnvironmentCalculator.limit(2, 3, 2));   // scorching: never cooled by a heater
        assertEquals(0, EnvironmentCalculator.limit(-1, 0, 0));  // water on normal: no cooling
        assertEquals(-1, EnvironmentCalculator.limit(-1, 2, 0)); // water on hot → warm
        assertEquals(0, EnvironmentCalculator.limit(-1, -2, 0)); // cold: never warmed by water
        assertEquals(0, EnvironmentCalculator.limit(0, 0, 3));
    }

    @Test
    void sourceLimitsFromTheSpec() {
        // campfire: at most "hot"
        assertEquals(TemperatureLevel.HOT, normal().source(EnvironmentCalculator.LIT_CAMPFIRE, 1).build().result().temperature());
        assertEquals(TemperatureLevel.HOT, new Builder(TemperatureLevel.WARM, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.LIT_CAMPFIRE, 1).build().result().temperature());
        assertEquals(TemperatureLevel.SCORCHING, new Builder(TemperatureLevel.SCORCHING, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.LIT_CAMPFIRE, 1).build().result().temperature());
        assertEquals(TemperatureLevel.NORMAL, new Builder(TemperatureLevel.COLD, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.LIT_CAMPFIRE, 1).build().result().temperature());
        // water: at least "normal"
        assertEquals(TemperatureLevel.NORMAL, normal().source(EnvironmentCalculator.WATER, 1).build().result().temperature());
        assertEquals(TemperatureLevel.NORMAL, new Builder(TemperatureLevel.WARM, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.WATER, 1).build().result().temperature());
        assertEquals(TemperatureLevel.WARM, new Builder(TemperatureLevel.HOT, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.WATER, 1).build().result().temperature());
        assertEquals(TemperatureLevel.COLD, new Builder(TemperatureLevel.COLD, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.WATER, 1).build().result().temperature());
        // ice: at least "cool"; lava: down to "arid"; fire: down to "dry"
        assertEquals(TemperatureLevel.COLD, new Builder(TemperatureLevel.COLD, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.ICE, 1).build().result().temperature());
        assertEquals(HumidityLevel.DRY, normal().source(EnvironmentCalculator.FIRE, 1).build().result().humidity());
        assertEquals(HumidityLevel.DRY, new Builder(TemperatureLevel.NORMAL, HumidityLevel.DRY)
                .source(EnvironmentCalculator.FIRE, 1).build().result().humidity());
    }

    @Test
    void sameDirectionDoesNotStack() {
        Builder builder = normal();
        for (int i = 0; i < 3; i++) {
            builder.source(EnvironmentCalculator.LAVA, 1);
        }
        builder.source(EnvironmentCalculator.FIRE, 1);
        EnvironmentBreakdown result = builder.build();
        assertEquals(3, result.heating());   // not 9 (+2 of fire ignored too)
        assertEquals(-2, result.drying());
        assertEquals(EnvironmentSnapshot.of(3, -2), result.result());
    }

    @Test
    void strongestAfterAttenuationWins() {
        // lava at distance 3 (+1) loses against a lit campfire at distance 1 (+2)
        EnvironmentBreakdown result = normal().source(EnvironmentCalculator.LAVA, 3)
                .source(EnvironmentCalculator.LIT_CAMPFIRE, 1).build();
        assertEquals(2, result.heating());
        assertEquals(-1, result.drying());
    }

    @Test
    void heatingAndCoolingCombine() {
        EnvironmentBreakdown result = normal().source(EnvironmentCalculator.LAVA, 1)
                .source(EnvironmentCalculator.PACKED_ICE, 1).source(EnvironmentCalculator.WATER, 1).build();
        assertEquals(3, result.heating());
        assertEquals(-2, result.cooling()); // packed ice; water cannot cool below normal anyway
        assertEquals(2, result.humidifying());
        assertEquals(-2, result.drying());
        assertEquals(new EnvironmentSnapshot(TemperatureLevel.WARM, HumidityLevel.NORMAL), result.result());
    }

    @Test
    void rainAndClamping() {
        assertEquals(HumidityLevel.HUMID, normal().rain(true).build().result().humidity());
        assertEquals(HumidityLevel.SATURATED,
                new Builder(TemperatureLevel.NORMAL, HumidityLevel.HUMID).source(EnvironmentCalculator.WATER, 1).rain(true)
                        .build().result().humidity()); // 1 + 2 + 1 = 4 → clamped to 2
        assertEquals(HumidityLevel.ARID, new Builder(TemperatureLevel.HOT, HumidityLevel.ARID)
                .source(EnvironmentCalculator.LAVA, 1).build().result().humidity());
        assertEquals(TemperatureLevel.SCORCHING, new Builder(TemperatureLevel.HOT, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.LAVA, 1).build().result().temperature());
        assertEquals(TemperatureLevel.FREEZING, new Builder(TemperatureLevel.COLD, HumidityLevel.NORMAL)
                .source(EnvironmentCalculator.BLUE_ICE, 1).build().result().temperature());
    }

    // ---- Phase 6 spec 14: the transformation environments can be built with existing sources ----------

    private static final EnvironmentCondition HOT_HUMID = new EnvironmentCondition(java.util.Optional.of(TemperatureLevel.HOT),
            java.util.Optional.empty(), java.util.Optional.of(HumidityLevel.HUMID), java.util.Optional.empty());
    private static final EnvironmentCondition COLD_HUMID = new EnvironmentCondition(java.util.Optional.empty(),
            java.util.Optional.of(TemperatureLevel.COLD), java.util.Optional.of(HumidityLevel.HUMID), java.util.Optional.empty());

    @Test
    void campfireAndWaterOnPlainsAreHotAndHumid() {
        // plains (normal / normal): campfire +2 / -1, water 0 (cannot cool below normal) / +2 → hot / humid
        EnvironmentBreakdown both = normal().source(EnvironmentCalculator.LIT_CAMPFIRE, 1)
                .source(EnvironmentCalculator.WATER, 1).build();
        assertEquals(new EnvironmentSnapshot(TemperatureLevel.HOT, HumidityLevel.HUMID), both.result());
        assertTrue(HOT_HUMID.test(both.result()));
        // without the lit campfire (or without the water) the condition fails
        assertFalse(HOT_HUMID.test(normal().source(EnvironmentCalculator.WATER, 1).build().result()));
        assertFalse(HOT_HUMID.test(normal().source(EnvironmentCalculator.LIT_CAMPFIRE, 1).build().result()));
    }

    @Test
    void coldAndHumidWithoutCraftedBlocks() {
        // snowy plains (temperature 0.0 → cold, downfall 0.5 → normal) next to water: cold / saturated
        Builder snowyPlains = new Builder(EnvironmentCalculator.temperatureOf(0.0F), EnvironmentCalculator.humidityOf(0.5F));
        EnvironmentSnapshot waterside = snowyPlains.source(EnvironmentCalculator.WATER, 1).build().result();
        assertEquals(new EnvironmentSnapshot(TemperatureLevel.COLD, HumidityLevel.SATURATED), waterside);
        assertTrue(COLD_HUMID.test(waterside));
        // any biome base of normal: packed ice (-2, down to cold) + water (+2) also works
        EnvironmentSnapshot built = normal().source(EnvironmentCalculator.PACKED_ICE, 1)
                .source(EnvironmentCalculator.WATER, 1).build().result();
        assertTrue(COLD_HUMID.test(built), "packed ice + water: " + built);
        // taiga (cool, humid) is not cold enough on its own; packed ice brings it to cold
        Builder taiga = new Builder(EnvironmentCalculator.temperatureOf(0.25F), EnvironmentCalculator.humidityOf(0.8F));
        assertFalse(COLD_HUMID.test(new Builder(TemperatureLevel.COOL, HumidityLevel.HUMID).build().result()));
        assertTrue(COLD_HUMID.test(taiga.source(EnvironmentCalculator.PACKED_ICE, 1).build().result()));
        // plain ice only reaches cool: not enough
        assertFalse(COLD_HUMID.test(normal().source(EnvironmentCalculator.ICE, 1).source(EnvironmentCalculator.WATER, 1)
                .build().result()));
    }

    @Test
    void incompleteIsReported() {
        assertTrue(normal().build().complete());
        assertFalse(normal().incomplete().build().complete());
    }
}
