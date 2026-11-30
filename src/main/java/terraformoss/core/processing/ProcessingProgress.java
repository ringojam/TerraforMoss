package terraformoss.core.processing;

/**
 * Energy (μMoE) accumulated towards one processing operation. Pure logic (no Minecraft types), unit-tested.
 * Phase 2 called the unit "WU"; 1 WU = 1 μMoE.
 *
 * <p>The required amount is not stored here: it always comes from the recipe and is passed in, so the same
 * value is never kept in two places.
 */
public final class ProcessingProgress {
    private long value;

    /** Current accumulated μMoE (never negative). */
    public long value() {
        return value;
    }

    /**
     * Adds μMoE, capped at what is still missing for {@code required}.
     *
     * @return the accepted amount; 0 for non-positive {@code amount} or {@code required}, or when already complete
     */
    public long accept(long amount, long required) {
        if (amount <= 0 || required <= 0) {
            return 0;
        }
        long missing = required - value;
        if (missing <= 0) {
            return 0;
        }
        long accepted = Math.min(amount, missing);
        value += accepted;
        return accepted;
    }

    public boolean isComplete(long required) {
        return required > 0 && value >= required;
    }

    /** Progress ratio 0.0..1.0 for display. */
    public static double ratio(long value, long required) {
        if (required <= 0) {
            return 0.0;
        }
        return Math.min(1.0, Math.max(0.0, (double) value / required));
    }

    public void reset() {
        value = 0;
    }

    /** Restores a saved value; negative values are treated as 0. */
    public void set(long value) {
        this.value = Math.max(0, value);
    }
}
