package terraformoss.core.energy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

/** MoE unit definitions and display format (spec 3.1 / 3.3). */
class MoeUnitsTest {
    @Test
    void unitRelations() {
        assertEquals(1_000_000L, MoeUnits.MICRO_PER_MOE);
        assertEquals(1_000L, MoeUnits.MICRO_PER_MILLI);
        assertEquals(1L, MoeUnits.MICRO_PER_LEGACY_WU); // 1 WU = 1 μMoE: old values are kept as is
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1          | 1 μMoE",
            "128        | 128 μMoE",
            "512        | 512 μMoE",
            "999        | 999 μMoE",
            "1000       | 1 mMoE",
            "16384      | 16.384 mMoE",
            "999999     | 999.999 mMoE",
            "1000000    | 1 MoE",
            "10000000   | 10 MoE",
            "1234567    | 1.234567 MoE",
            "0          | 0 μMoE",
    })
    void formatsWithTheBestUnitExactly(long microMoe, String expected) {
        assertEquals(expected, MoeUnits.format(microMoe));
    }

    @Test
    void progressUsesTheUnitOfTheRequiredAmount() {
        assertEquals("12 / 32 μMoE", MoeUnits.formatProgress(12, 32));
        assertEquals("0.5 / 2.048 mMoE", MoeUnits.formatProgress(500, 2_048));
        assertEquals("0.000001 / 1 MoE", MoeUnits.formatProgress(1, 1_000_000));
    }

    @Test
    void handlesExtremes() {
        assertEquals("9223372036854.775807 MoE", MoeUnits.format(Long.MAX_VALUE));
        assertEquals(MoeUnits.Unit.MOE, MoeUnits.unitFor(Long.MIN_VALUE));
    }
}
