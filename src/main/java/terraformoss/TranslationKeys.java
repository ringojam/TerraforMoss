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
