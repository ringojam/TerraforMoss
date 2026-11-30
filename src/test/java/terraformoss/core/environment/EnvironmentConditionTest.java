package terraformoss.core.environment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Environment conditions on levels (inclusive bounds, optional, compared by explicit values). */
class EnvironmentConditionTest {
    private static final EnvironmentCondition COMBINED = new EnvironmentCondition(Optional.of(TemperatureLevel.WARM),
            Optional.of(TemperatureLevel.HOT), Optional.empty(), Optional.of(HumidityLevel.NORMAL));

    @Test
    void boundsAreInclusive() {
        assertTrue(COMBINED.test(new EnvironmentSnapshot(TemperatureLevel.WARM, HumidityLevel.NORMAL)));
        assertTrue(COMBINED.test(new EnvironmentSnapshot(TemperatureLevel.HOT, HumidityLevel.ARID)));
        assertFalse(COMBINED.test(new EnvironmentSnapshot(TemperatureLevel.NORMAL, HumidityLevel.NORMAL)));
        assertFalse(COMBINED.test(new EnvironmentSnapshot(TemperatureLevel.SCORCHING, HumidityLevel.NORMAL)));
        assertFalse(COMBINED.test(new EnvironmentSnapshot(TemperatureLevel.WARM, HumidityLevel.HUMID)));
    }

    @Test
    void missingBoundsAreUnlimited() {
        assertFalse(EnvironmentCondition.NONE.isRestricted());
        assertTrue(EnvironmentCondition.NONE.test(new EnvironmentSnapshot(TemperatureLevel.FREEZING, HumidityLevel.SATURATED)));
        EnvironmentCondition hot = new EnvironmentCondition(Optional.of(TemperatureLevel.HOT), Optional.empty(),
                Optional.empty(), Optional.empty());
        assertTrue(hot.isRestricted());
        assertTrue(hot.test(new EnvironmentSnapshot(TemperatureLevel.SCORCHING, HumidityLevel.ARID)));
        assertFalse(hot.test(new EnvironmentSnapshot(TemperatureLevel.WARM, HumidityLevel.ARID)));
    }

    @Test
    void minGreaterThanMaxIsInvalid() {
        assertNull(COMBINED.validate());
        assertNotNull(new EnvironmentCondition(Optional.of(TemperatureLevel.HOT), Optional.of(TemperatureLevel.WARM),
                Optional.empty(), Optional.empty()).validate());
        assertNotNull(new EnvironmentCondition(Optional.empty(), Optional.empty(), Optional.of(HumidityLevel.HUMID),
                Optional.of(HumidityLevel.DRY)).validate());
        assertNull(new EnvironmentCondition(Optional.of(TemperatureLevel.HOT), Optional.of(TemperatureLevel.HOT),
                Optional.empty(), Optional.empty()).validate()); // single level is fine
    }
}
