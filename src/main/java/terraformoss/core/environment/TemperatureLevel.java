package terraformoss.core.environment;

/**
 * Temperature as one of seven levels. {@link #value()} is the explicit comparison value (-3..3); the enum
 * ordinal is never used for comparisons or storage. {@link #id()} is used in recipe JSON and translation keys.
 */
public enum TemperatureLevel {
    FREEZING(-3, "freezing"),
    COLD(-2, "cold"),
    COOL(-1, "cool"),
    NORMAL(0, "normal"),
    WARM(1, "warm"),
    HOT(2, "hot"),
    SCORCHING(3, "scorching");

    public static final int MIN_VALUE = -3;
    public static final int MAX_VALUE = 3;

    private final int value;
    private final String id;

    TemperatureLevel(int value, String id) {
        this.value = value;
        this.id = id;
    }

    public int value() {
        return value;
    }

    public String id() {
        return id;
    }

    /** The level for {@code value}, clamped into -3..3. */
    public static TemperatureLevel of(int value) {
        int clamped = Math.clamp(value, MIN_VALUE, MAX_VALUE);
        for (TemperatureLevel level : values()) {
            if (level.value == clamped) {
                return level;
            }
        }
        throw new IllegalStateException("No temperature level " + clamped);
    }

    /** Null when {@code id} is unknown. */
    public static TemperatureLevel byId(String id) {
        for (TemperatureLevel level : values()) {
            if (level.id.equals(id)) {
                return level;
            }
        }
        return null;
    }
}
