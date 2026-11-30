package terraformoss.core.processing;

/** What a processing machine can currently do. Shown in the GUI; computed on the server. */
public enum ProcessingState {
    /** Input slot is empty. */
    NO_INPUT,
    /** The input matches no recipe of this machine. */
    NO_RECIPE,
    /** Several recipes accept the input and none is selected yet. */
    NO_SELECTION,
    /** The selected recipe needs more input items than present; waits for more. */
    INSUFFICIENT_INPUT,
    /** The selected recipe can run and no MoE has been applied yet. */
    READY,
    /** MoE has been applied to the selected recipe. */
    PROCESSING,
    /** The result does not fit into the output slot. */
    OUTPUT_FULL,
    /** The selected recipe's environment condition is not met (or the environment is not fully loaded). Paused. */
    ENVIRONMENT_UNSATISFIED;

    private static final ProcessingState[] VALUES = values();

    /** Decodes a synced ordinal; unknown values fall back to {@link #NO_INPUT}. */
    public static ProcessingState byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : NO_INPUT;
    }
}
