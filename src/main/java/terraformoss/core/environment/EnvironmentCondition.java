package terraformoss.core.environment;

import java.util.Optional;

/**
 * Environment required by a recipe: optional inclusive level bounds on temperature and humidity. A missing bound
 * means "no limit"; {@link #NONE} has no bounds at all. Bounds are compared by the levels' explicit values (never
 * the ordinal). Validity (min <= max) is enforced by the recipe codec ({@code RecipeCodecs.ENVIRONMENT});
 * {@link #validate()} holds the rule. Pure logic, no Minecraft types.
 */
public record EnvironmentCondition(Optional<TemperatureLevel> minTemperature, Optional<TemperatureLevel> maxTemperature,
                                   Optional<HumidityLevel> minHumidity, Optional<HumidityLevel> maxHumidity) {
    public static final EnvironmentCondition NONE =
            new EnvironmentCondition(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    /** Whether any bound is set (recipes without one never look at the environment). */
    public boolean isRestricted() {
        return minTemperature.isPresent() || maxTemperature.isPresent()
                || minHumidity.isPresent() || maxHumidity.isPresent();
    }

    public boolean temperatureOk(TemperatureLevel temperature) {
        return minTemperature.map(min -> temperature.value() >= min.value()).orElse(true)
                && maxTemperature.map(max -> temperature.value() <= max.value()).orElse(true);
    }

    public boolean humidityOk(HumidityLevel humidity) {
        return minHumidity.map(min -> humidity.value() >= min.value()).orElse(true)
                && maxHumidity.map(max -> humidity.value() <= max.value()).orElse(true);
    }

    /** Bounds are inclusive. */
    public boolean test(EnvironmentSnapshot environment) {
        return temperatureOk(environment.temperature()) && humidityOk(environment.humidity());
    }

    /** Null when valid, otherwise the reason (min greater than max). */
    public String validate() {
        if (minTemperature.isPresent() && maxTemperature.isPresent()
                && minTemperature.get().value() > maxTemperature.get().value()) {
            return "min_temperature " + minTemperature.get().id() + " > max_temperature " + maxTemperature.get().id();
        }
        if (minHumidity.isPresent() && maxHumidity.isPresent()
                && minHumidity.get().value() > maxHumidity.get().value()) {
            return "min_humidity " + minHumidity.get().id() + " > max_humidity " + maxHumidity.get().id();
        }
        return null;
    }
}
