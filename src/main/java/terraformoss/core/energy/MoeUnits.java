package terraformoss.core.energy;

import java.math.BigDecimal;

/**
 * MoE (Moss Energy) units. All energy is stored and computed as {@code long} μMoE (the internal unit);
 * no floating point is ever used for energy. Formatting is exact (decimal shift), never rounded.
 *
 * <pre>
 * 1 MoE  = 1,000,000 μMoE
 * 1 mMoE =     1,000 μMoE
 * 1 μMoE = 1 internal unit
 * 1 WU (Phase 2, legacy) = 1 μMoE
 * </pre>
 */
public final class MoeUnits {
    public static final long MICRO_PER_MILLI = 1_000L;
    public static final long MICRO_PER_MOE = 1_000_000L;
    /** Legacy Phase 2 Work Unit: values are taken over 1:1. */
    public static final long MICRO_PER_LEGACY_WU = 1L;

    private MoeUnits() {
    }

    /** Display units. Symbols are language independent, so they are not translated. */
    public enum Unit {
        MICRO("μMoE", 0),
        MILLI("mMoE", 3),
        MOE("MoE", 6);

        private final String symbol;
        private final int decimals;

        Unit(String symbol, int decimals) {
            this.symbol = symbol;
            this.decimals = decimals;
        }

        public String symbol() {
            return symbol;
        }
    }

    /** Largest unit in which {@code microMoe} is at least 1 (μMoE below 1,000, mMoE below 1,000,000). */
    public static Unit unitFor(long microMoe) {
        long magnitude = microMoe == Long.MIN_VALUE ? Long.MAX_VALUE : Math.abs(microMoe);
        if (magnitude >= MICRO_PER_MOE) {
            return Unit.MOE;
        }
        return magnitude >= MICRO_PER_MILLI ? Unit.MILLI : Unit.MICRO;
    }

    /** The number only, in {@code unit}, exact with trailing zeros removed: 16384 μMoE in MILLI → "16.384". */
    public static String formatNumber(long microMoe, Unit unit) {
        return BigDecimal.valueOf(microMoe, unit.decimals).stripTrailingZeros().toPlainString();
    }

    /** Number and symbol in the best unit: 1 → "1 μMoE", 16384 → "16.384 mMoE", 10000000 → "10 MoE". */
    public static String format(long microMoe) {
        Unit unit = unitFor(microMoe);
        return formatNumber(microMoe, unit) + " " + unit.symbol;
    }

    /** "current / required unit" with both numbers in the unit of {@code required}: "12 / 32 μMoE". */
    public static String formatProgress(long current, long required) {
        Unit unit = unitFor(required);
        return formatNumber(current, unit) + " / " + formatNumber(required, unit) + " " + unit.symbol;
    }
}
