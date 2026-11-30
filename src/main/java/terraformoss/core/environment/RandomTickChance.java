package terraformoss.core.environment;

import java.math.BigDecimal;

/**
 * Chance check and expected waiting time of environmental transformations driven by vanilla random ticks
 * (Phase 6). Pure logic, no Minecraft types.
 *
 * <p>Vanilla picks {@code randomTickSpeed} random positions per 16×16×16 section per game tick, so one block is
 * random-ticked with probability {@code randomTickSpeed / 4096} per tick. With a per-tick chance {@code c} the
 * expected number of ticks until a transformation is {@code 4096 / (randomTickSpeed × c)}: about 1,365 ticks
 * (≈ 68 s at 20 TPS) for the default speed 3 and c = 1. This is a theoretical mean (geometric distribution),
 * not a guaranteed time, and it only applies while the block is in a random-ticked (loaded, near a player) area.
 */
public final class RandomTickChance {
    /** Vanilla default of the {@code randomTickSpeed} game rule. */
    public static final int DEFAULT_RANDOM_TICK_SPEED = 3;
    /** Blocks per chunk section (16 × 16 × 16). */
    public static final int SECTION_BLOCKS = 4096;
    public static final int TICKS_PER_SECOND = 20;

    private RandomTickChance() {
    }

    /** Whether a random tick with the uniform roll {@code roll} in [0, 1) passes {@code chance} (0 < chance <= 1). */
    public static boolean passes(float chance, float roll) {
        return roll < chance;
    }

    /** Valid chance: 0 < chance <= 1 (NaN is invalid). */
    public static boolean isValidChance(float chance) {
        return chance > 0.0F && chance <= 1.0F;
    }

    /** Expected ticks until the transformation, {@code 4096 / (speed × chance)}. */
    public static double averageTicks(float chance, int randomTickSpeed) {
        if (!isValidChance(chance) || randomTickSpeed <= 0) {
            throw new IllegalArgumentException("chance " + chance + ", random tick speed " + randomTickSpeed);
        }
        return SECTION_BLOCKS / (randomTickSpeed * (double) chance);
    }

    /** Expected seconds at 20 TPS, rounded to whole seconds (68 for chance 1 at speed 3). */
    public static long averageSeconds(float chance, int randomTickSpeed) {
        return Math.round(averageTicks(chance, randomTickSpeed) / TICKS_PER_SECOND);
    }

    /** Chance as a percentage without float noise: 1 → "100", 0.1 → "10", 0.005 → "0.5". */
    public static String percent(float chance) {
        return new BigDecimal(Float.toString(chance)).movePointRight(2).stripTrailingZeros().toPlainString();
    }
}
