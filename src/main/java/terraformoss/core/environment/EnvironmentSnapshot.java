package terraformoss.core.environment;

/**
 * Temperature and humidity level at one position (game values, not physics). No Minecraft types.
 * (Phase 5 first used °C / %; replaced by discrete levels.)
 */
public record EnvironmentSnapshot(TemperatureLevel temperature, HumidityLevel humidity) {
    public static final EnvironmentSnapshot NORMAL = new EnvironmentSnapshot(TemperatureLevel.NORMAL, HumidityLevel.NORMAL);

    /** From level values; out-of-range values are clamped into the level ranges. */
    public static EnvironmentSnapshot of(int temperature, int humidity) {
        return new EnvironmentSnapshot(TemperatureLevel.of(temperature), HumidityLevel.of(humidity));
    }
}
