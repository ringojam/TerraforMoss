package terraformoss.core.environment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** Random-tick chance check and the theoretical mean time shown in JEI (Phase 6). */
class RandomTickChanceTest {
    @Test
    void rollPassesBelowTheChance() {
        assertTrue(RandomTickChance.passes(1.0F, 0.0F));
        assertTrue(RandomTickChance.passes(1.0F, 0.99999994F)); // the largest nextFloat() value
        assertTrue(RandomTickChance.passes(0.25F, 0.2499F));
        assertFalse(RandomTickChance.passes(0.25F, 0.25F));
        assertFalse(RandomTickChance.passes(0.25F, 0.9F));
    }

    @Test
    void passRateMatchesTheChance() {
        Random random = new Random(20261130L); // fixed seed: deterministic
        int passed = 0;
        int trials = 100_000;
        for (int i = 0; i < trials; i++) {
            if (RandomTickChance.passes(0.3F, random.nextFloat())) {
                passed++;
            }
        }
        assertEquals(0.3, passed / (double) trials, 0.01);
    }

    @Test
    void validChances() {
        assertTrue(RandomTickChance.isValidChance(1.0F));
        assertTrue(RandomTickChance.isValidChance(Float.MIN_VALUE));
        assertFalse(RandomTickChance.isValidChance(0.0F));
        assertFalse(RandomTickChance.isValidChance(-0.1F));
        assertFalse(RandomTickChance.isValidChance(1.0001F));
        assertFalse(RandomTickChance.isValidChance(Float.NaN));
    }

    @Test
    void averageTimeFromTheSpec() {
        assertEquals(4096.0 / 3.0, RandomTickChance.averageTicks(1.0F, 3), 1e-9);
        assertEquals(68, RandomTickChance.averageSeconds(1.0F, 3));    // spec: 約68秒
        assertEquals(137, RandomTickChance.averageSeconds(0.5F, 3));
        assertEquals(20, RandomTickChance.averageSeconds(1.0F, 10));
        assertThrows(IllegalArgumentException.class, () -> RandomTickChance.averageTicks(0.0F, 3));
        assertThrows(IllegalArgumentException.class, () -> RandomTickChance.averageTicks(1.0F, 0));
    }

    @Test
    void percentWithoutFloatNoise() {
        assertEquals("100", RandomTickChance.percent(1.0F));
        assertEquals("10", RandomTickChance.percent(0.1F));
        assertEquals("0.5", RandomTickChance.percent(0.005F));
        assertEquals("33.3", RandomTickChance.percent(0.333F));
    }
}
