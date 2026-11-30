package terraformoss.environment;

import java.util.Optional;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import terraformoss.TranslationKeys;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;

/**
 * Translatable texts for environment levels, shared by the machine GUI, JEI, the command and the HUD (common code,
 * no client classes). Only level names are shown — no °C / % values.
 */
public final class EnvironmentTexts {
    private EnvironmentTexts() {
    }

    /** "常温" / "Normal". */
    public static Component name(TemperatureLevel level) {
        return Component.translatable(TranslationKeys.temperatureLevel(level.id()));
    }

    /** "普通" / "Normal". */
    public static Component name(HumidityLevel level) {
        return Component.translatable(TranslationKeys.humidityLevel(level.id()));
    }

    /** "Warm – Hot", "Warm or higher", "Cool or lower"; a single level when min == max; null when unbounded. */
    @Nullable
    public static <L> Component range(Optional<L> min, Optional<L> max, Function<L, Component> name) {
        if (min.isPresent() && max.isPresent()) {
            return min.get() == max.get() ? name.apply(min.get())
                    : Component.translatable(TranslationKeys.RANGE_BETWEEN, name.apply(min.get()), name.apply(max.get()));
        }
        if (min.isPresent()) {
            return Component.translatable(TranslationKeys.RANGE_AT_LEAST, name.apply(min.get()));
        }
        return max.map(level -> Component.translatable(TranslationKeys.RANGE_AT_MOST, name.apply(level))).orElse(null);
    }

    /** "+2" / "-1" / "+0": steps of a contribution (command output). */
    public static Component steps(int steps) {
        return Component.literal((steps >= 0 ? "+" : "") + steps);
    }
}
