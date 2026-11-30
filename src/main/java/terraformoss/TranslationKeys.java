package terraformoss;

import java.util.Locale;
import terraformoss.core.processing.ProcessingState;
import terraformoss.recipe.ProcessingKind;

/**
 * Translation keys that are not derived from a registry entry. Shared by game code, the client GUI, the JEI
 * plugin and the language datagen (so no common/datagen code has to reference client or JEI classes).
 * MoE amounts are inserted as already formatted strings ({@code MoeUnits.format}).
 */
public final class TranslationKeys {
    private static final String GUI = "gui." + Terraformoss.MOD_ID + ".";
    private static final String JEI = "jei." + Terraformoss.MOD_ID + ".";

    /** "Progress: %s (%s%%)": "12 / 32 μMoE", percentage. */
    public static final String GUI_PROCESSING_PROGRESS = GUI + "processing.progress";
    /** Work button label: "%s" = MoE per press, e.g. "+1 μMoE". */
    public static final String GUI_WORK_BUTTON = GUI + "processing.work_button";
    /** Tier 1 grinder operation hint (GUI and JEI). */
    public static final String GRINDER_JUMP_HINT = GUI + "moss_grinder.jump_hint";

    /** Recipe selection panel: title, "×%s → ×%s" (input count, output count), tooltip lines. */
    public static final String GUI_RECIPE_SELECT_TITLE = GUI + "recipe_select.title";
    public static final String GUI_RECIPE_SELECT_COUNTS = GUI + "recipe_select.counts";
    /** "Input: %s ×%s". */
    public static final String GUI_RECIPE_SELECT_INPUT = GUI + "recipe_select.input";
    /** "Output: %s ×%s". */
    public static final String GUI_RECIPE_SELECT_OUTPUT = GUI + "recipe_select.output";
    /** "Required MoE: %s". */
    public static final String GUI_RECIPE_SELECT_MOE = GUI + "recipe_select.required_moe";
    public static final String GUI_RECIPE_SELECT_INSUFFICIENT = GUI + "recipe_select.insufficient";
    public static final String GUI_RECIPE_SELECT_SELECTED = GUI + "recipe_select.selected";

    /** Action bar message when the player is too hungry to turn the hand crank: "%s" = minimum food level. */
    public static final String HAND_CRANK_TOO_HUNGRY = "message." + Terraformoss.MOD_ID + ".hand_crank.too_hungry";
    /** JEI information page of the hand crank: output ("%s" = formatted MoE), attachment, hunger ("%s" = food). */
    public static final String JEI_INFO_HAND_CRANK_OUTPUT = JEI + "info.hand_crank.output";
    public static final String JEI_INFO_HAND_CRANK_ATTACH = JEI + "info.hand_crank.attach";
    public static final String JEI_INFO_HAND_CRANK_HUNGER = JEI + "info.hand_crank.hunger";

    /** "Required MoE: %s" (formatted amount). */
    public static final String JEI_REQUIRED_MOE = JEI + "required_moe";

    // ---- Environment (Phase 5) ----------------------------------------------------------------------
    private static final String ENV = "environment." + Terraformoss.MOD_ID + ".";
    /** Ranges of levels: "%s～%s", "%s or higher", "%s or lower" (arguments are level names). */
    public static final String RANGE_BETWEEN = ENV + "range.between";
    public static final String RANGE_AT_LEAST = ENV + "range.at_least";
    public static final String RANGE_AT_MOST = ENV + "range.at_most";
    /** "Temperature: %s" / "Humidity: %s" (current values). */
    public static final String ENV_TEMPERATURE = ENV + "temperature";
    public static final String ENV_HUMIDITY = ENV + "humidity";
    /** "Required temperature: %s" / "Required humidity: %s" (GUI and JEI). */
    public static final String ENV_REQUIRED_TEMPERATURE = ENV + "required_temperature";
    public static final String ENV_REQUIRED_HUMIDITY = ENV + "required_humidity";
    /** Shown instead of values when part of the range is not loaded. */
    public static final String ENV_UNAVAILABLE = ENV + "unavailable";
    /** GUI line "Temperature: %s  Humidity: %s". */
    public static final String GUI_ENVIRONMENT = GUI + "environment";

    // Environment command (/terraformoss environment)
    private static final String COMMAND = "command." + Terraformoss.MOD_ID + ".environment.";
    public static final String COMMAND_HEADER = COMMAND + "header";
    public static final String COMMAND_BIOME = COMMAND + "biome";
    public static final String COMMAND_DIMENSION_BASE = COMMAND + "dimension_base";
    public static final String COMMAND_BASE_TEMPERATURE = COMMAND + "base_temperature";
    public static final String COMMAND_BASE_HUMIDITY = COMMAND + "base_humidity";
    public static final String COMMAND_HEATING = COMMAND + "heating";
    public static final String COMMAND_COOLING = COMMAND + "cooling";
    public static final String COMMAND_HUMIDIFYING = COMMAND + "humidifying";
    public static final String COMMAND_DRYING = COMMAND + "drying";
    public static final String COMMAND_WEATHER = COMMAND + "weather";
    public static final String COMMAND_RESULT = COMMAND + "result";
    public static final String COMMAND_INCOMPLETE = COMMAND + "incomplete";
    public static final String COMMAND_NOT_LOADED = COMMAND + "not_loaded";

    // Player environment HUD
    private static final String HUD = "hud." + Terraformoss.MOD_ID + ".";
    public static final String HUD_TITLE = HUD + "title";
    public static final String KEY_CATEGORY = "key.categories." + Terraformoss.MOD_ID;
    public static final String KEY_TOGGLE_ENVIRONMENT_HUD = "key." + Terraformoss.MOD_ID + ".toggle_environment_hud";

    /** Name of a temperature level, e.g. "environment.terraformoss.temperature.warm". */
    public static String temperatureLevel(String id) {
        return ENV + "temperature." + id;
    }

    /** Name of a humidity level, e.g. "environment.terraformoss.humidity.humid". */
    public static String humidityLevel(String id) {
        return ENV + "humidity." + id;
    }

    private TranslationKeys() {
    }

    public static String processingState(ProcessingState state) {
        return GUI + "processing.state." + state.name().toLowerCase(Locale.ROOT);
    }

    /** JEI category title of a processing kind, e.g. "jei.terraformoss.pressing". */
    public static String jeiCategory(ProcessingKind kind) {
        return JEI + kind.getName();
    }
}
