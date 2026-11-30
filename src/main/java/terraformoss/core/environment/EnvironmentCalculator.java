package terraformoss.core.environment;

/**
 * Turns sampled facts (base climate, nearby sources with distances, rain) into temperature and humidity levels.
 * Pure logic, no Minecraft types; all values are provisional and defined here in one place. Everything is
 * integer level steps (temperature -3..3, humidity -2..2).
 *
 * <pre>
 * final = base level (biome or dimension)
 *       + strongest heating + strongest cooling           (temperature)
 *       + strongest humidifying + strongest drying + rain (humidity)
 *       → clamped into the level ranges
 * </pre>
 * Each of the four directions uses only its single strongest (attenuated, limited) source, so stacking many
 * sources does not add up (three adjacent lava blocks still give +3, not +9). A source loses 1 step of strength
 * per block of distance beyond the first (lava: +3 at 1, +2 at 2, +1 at 3).
 *
 * <p><b>Source limits</b> (user request): every source effect has a limit level. A warming / humidifying source
 * can raise the base level at most up to its limit, a cooling / drying source can lower it at most down to its
 * limit (campfire: up to "hot"; water: down to "normal"). A source never pushes in the opposite direction: when
 * the base is already beyond the limit, its effect is 0. Limits are applied against the base level.
 */
public final class EnvironmentCalculator {
    /** Neighbour range: positions with Manhattan distance 1..RANGE from the centre (the centre itself excluded). */
    public static final int RANGE = 3;
    /** Humidity steps added when the position is actually exposed to rain. */
    public static final int RAIN_HUMIDITY = 1;

    // Biome climate → level (provisional). A value below a threshold maps to that level; above the last: the max.
    /** Upper bounds (exclusive) of FREEZING, COLD, COOL, NORMAL, WARM, HOT; anything higher is SCORCHING. */
    private static final float[] TEMPERATURE_THRESHOLDS = {-0.5F, 0.15F, 0.5F, 0.95F, 1.5F, 2.5F};
    /** Upper bounds (exclusive) of ARID, DRY, NORMAL, HUMID; anything higher is SATURATED. */
    private static final float[] DOWNFALL_THRESHOLDS = {0.1F, 0.35F, 0.65F, 0.85F};

    private EnvironmentCalculator() {
    }

    /**
     * Effect of one source at distance 1 (full strength), in level steps, with its limits: the highest level a
     * positive step may reach / the lowest level a negative step may reach.
     */
    public record SourceEffect(int temperature, TemperatureLevel temperatureLimit, int humidity,
                               HumidityLevel humidityLimit) {
        public static final SourceEffect NONE =
                new SourceEffect(0, TemperatureLevel.NORMAL, 0, HumidityLevel.NORMAL);
    }

    // Source effects (steps at distance 1 → limit). Identified in the world by tags (see EnvironmentSources).
    public static final SourceEffect LAVA =
            new SourceEffect(3, TemperatureLevel.SCORCHING, -2, HumidityLevel.ARID);
    public static final SourceEffect FIRE =
            new SourceEffect(2, TemperatureLevel.HOT, -1, HumidityLevel.DRY);
    public static final SourceEffect LIT_CAMPFIRE =
            new SourceEffect(2, TemperatureLevel.HOT, -1, HumidityLevel.DRY);
    public static final SourceEffect WATER =
            new SourceEffect(-1, TemperatureLevel.NORMAL, 2, HumidityLevel.SATURATED);
    public static final SourceEffect ICE =
            new SourceEffect(-1, TemperatureLevel.COOL, 0, HumidityLevel.NORMAL);
    public static final SourceEffect PACKED_ICE =
            new SourceEffect(-2, TemperatureLevel.COLD, 0, HumidityLevel.NORMAL);
    public static final SourceEffect BLUE_ICE =
            new SourceEffect(-3, TemperatureLevel.FREEZING, 0, HumidityLevel.NORMAL);

    /** Vanilla biome temperature → level (plains 0.8 → NORMAL, taiga 0.25 → COOL, desert 2.0 → HOT). */
    public static TemperatureLevel temperatureOf(float biomeTemperature) {
        for (int i = 0; i < TEMPERATURE_THRESHOLDS.length; i++) {
            if (biomeTemperature < TEMPERATURE_THRESHOLDS[i]) {
                return TemperatureLevel.of(TemperatureLevel.MIN_VALUE + i);
            }
        }
        return TemperatureLevel.SCORCHING;
    }

    /** Vanilla biome downfall → level (desert 0 → ARID, plains 0.4 → NORMAL, jungle 0.9 → SATURATED). */
    public static HumidityLevel humidityOf(float biomeDownfall) {
        for (int i = 0; i < DOWNFALL_THRESHOLDS.length; i++) {
            if (biomeDownfall < DOWNFALL_THRESHOLDS[i]) {
                return HumidityLevel.of(HumidityLevel.MIN_VALUE + i);
            }
        }
        return HumidityLevel.SATURATED;
    }

    /** {@code steps} at {@code distance}: the absolute value shrinks by 1 per block beyond 1, never below 0. */
    public static int attenuate(int steps, int distance) {
        if (distance < 1 || distance > RANGE) {
            return 0;
        }
        int magnitude = Math.max(0, Math.abs(steps) - (distance - 1));
        return Integer.signum(steps) * magnitude;
    }

    /**
     * {@code steps} applied to {@code base}, limited by {@code limit}: a positive step stops at the limit, a
     * negative one at the limit from above; 0 when the base is already beyond the limit (never reversed).
     */
    public static int limit(int steps, int base, int limit) {
        if (steps > 0) {
            return Math.max(0, Math.min(steps, limit - base));
        }
        if (steps < 0) {
            return Math.min(0, Math.max(steps, limit - base));
        }
        return 0;
    }

    /** Collects sources and builds the result. Not thread-safe; one per calculation. */
    public static final class Builder {
        private final int baseTemperature;
        private final int baseHumidity;
        private int heating;
        private int cooling;
        private int humidifying;
        private int drying;
        private int weather;
        private boolean complete = true;

        public Builder(TemperatureLevel baseTemperature, HumidityLevel baseHumidity) {
            this.baseTemperature = baseTemperature.value();
            this.baseHumidity = baseHumidity.value();
        }

        /** Adds one source at {@code distance} (attenuated, then limited); only the strongest per direction is kept. */
        public Builder source(SourceEffect effect, int distance) {
            int temperature = limit(attenuate(effect.temperature(), distance), baseTemperature,
                    effect.temperatureLimit().value());
            int humidity = limit(attenuate(effect.humidity(), distance), baseHumidity, effect.humidityLimit().value());
            heating = Math.max(heating, temperature);
            cooling = Math.min(cooling, temperature);
            humidifying = Math.max(humidifying, humidity);
            drying = Math.min(drying, humidity);
            return this;
        }

        public Builder rain(boolean exposedToRain) {
            weather = exposedToRain ? RAIN_HUMIDITY : 0;
            return this;
        }

        /** Marks the result incomplete (part of the range was not loaded). */
        public Builder incomplete() {
            complete = false;
            return this;
        }

        public EnvironmentBreakdown build() {
            EnvironmentSnapshot result = EnvironmentSnapshot.of(baseTemperature + heating + cooling,
                    baseHumidity + humidifying + drying + weather);
            return new EnvironmentBreakdown(TemperatureLevel.of(baseTemperature), HumidityLevel.of(baseHumidity),
                    heating, cooling, humidifying, drying, weather, result, complete);
        }
    }

    /**
     * Result with every contribution (in steps), for display / debugging. {@code complete} is false when part of
     * the sampled range was not loaded: the values are then a best effort and recipes with conditions must wait.
     */
    public record EnvironmentBreakdown(TemperatureLevel baseTemperature, HumidityLevel baseHumidity, int heating,
                                       int cooling, int humidifying, int drying, int weather,
                                       EnvironmentSnapshot result, boolean complete) {
    }
}
