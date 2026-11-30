package terraformoss.core.environment;

/**
 * Humidity as one of five levels. {@link #value()} is the explicit comparison value (-2..2); the enum ordinal is
 * never used for comparisons or storage. {@link #id()} is used in recipe JSON and translation keys.
 */
public enum HumidityLevel {
    ARID(-2, "arid"),
    DRY(-1, "dry"),
    NORMAL(0, "normal"),
    HUMID(1, "humid"),
    SATURATED(2, "saturated");

    public static final int MIN_VALUE = -2;
    public static final int MAX_VALUE = 2;

    private final int value;
    private final String id;

    HumidityLevel(int value, String id) {
        this.value = value;
        this.id = id;
    }

    public int value() {
        return value;
    }

    public String id() {
        return id;
    }

    /** The level for {@code value}, clamped into -2..2. */
    public static HumidityLevel of(int value) {
        int clamped = Math.clamp(value, MIN_VALUE, MAX_VALUE);
        for (HumidityLevel level : values()) {
            if (level.value == clamped) {
                return level;
            }
        }
        throw new IllegalStateException("No humidity level " + clamped);
    }

    /** Null when {@code id} is unknown. */
    public static HumidityLevel byId(String id) {
        for (HumidityLevel level : values()) {
            if (level.id.equals(id)) {
                return level;
            }
        }
        return null;
    }
}
