package terraformoss.compat.jei;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import net.minecraft.network.chat.Component;
import terraformoss.TranslationKeys;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.RandomTickChance;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.environment.EnvironmentTexts;

/**
 * The text block shared by random-tick recipe categories (environmental transformation, drying): required
 * temperature, required humidity, a note line, the chance and the theoretical average time (5 lines). Values come
 * from the recipe; level names from {@link EnvironmentTexts}.
 */
final class RandomTickRecipeLines {
    static final int LINE = 11;
    static final int LINES = 5;
    private static final int TEXT_COLOR = 0xFF606060;

    private RandomTickRecipeLines() {
    }

    /** Adds the 5 lines from {@code y}; the average time is on the last line ({@link #averageY}). */
    static void add(IRecipeExtrasBuilder builder, int width, int y, EnvironmentCondition condition, float chance,
                    Component note, String averageKey) {
        Component temperature = EnvironmentTexts.range(condition.minTemperature(), condition.maxTemperature(),
                (TemperatureLevel level) -> EnvironmentTexts.name(level));
        if (temperature != null) {
            line(builder, width, Component.translatable(TranslationKeys.ENV_REQUIRED_TEMPERATURE, temperature), y);
        }
        Component humidity = EnvironmentTexts.range(condition.minHumidity(), condition.maxHumidity(),
                (HumidityLevel level) -> EnvironmentTexts.name(level));
        if (humidity != null) {
            line(builder, width, Component.translatable(TranslationKeys.ENV_REQUIRED_HUMIDITY, humidity), y + LINE);
        }
        line(builder, width, note, y + 2 * LINE);
        line(builder, width, Component.translatable(TranslationKeys.JEI_ENVIRONMENTAL_CHANCE,
                RandomTickChance.percent(chance)), y + 3 * LINE);
        line(builder, width, Component.translatable(averageKey,
                RandomTickChance.averageSeconds(chance, RandomTickChance.DEFAULT_RANDOM_TICK_SPEED)), averageY(y));
    }

    static int averageY(int y) {
        return y + 4 * LINE;
    }

    /** Explains, when hovering the average-time line, that it is a theoretical value. */
    static void averageTooltip(ITooltipBuilder tooltip, int y, double mouseY) {
        int averageY = averageY(y);
        if (mouseY >= averageY && mouseY < averageY + LINE) {
            tooltip.add(Component.translatable(TranslationKeys.JEI_ENVIRONMENTAL_AVERAGE_NOTE,
                    RandomTickChance.DEFAULT_RANDOM_TICK_SPEED));
        }
    }

    static void line(IRecipeExtrasBuilder builder, int width, Component text, int y) {
        builder.addText(text, width, 10)
                .setPosition(0, y, width, 10, HorizontalAlignment.CENTER, VerticalAlignment.TOP)
                .setColor(TEXT_COLOR);
    }
}
