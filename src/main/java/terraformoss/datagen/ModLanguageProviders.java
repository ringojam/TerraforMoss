package terraformoss.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.core.processing.ProcessingState;
import terraformoss.recipe.ProcessingKind;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModCreativeTabs;
import terraformoss.registry.ModItems;

/** en_us / ja_jp. Every user-facing string goes through here; never hard-code display text. */
final class ModLanguageProviders {
    private ModLanguageProviders() {
    }

    static final class EnUs extends LanguageProvider {
        EnUs(PackOutput output) {
            super(output, Terraformoss.MOD_ID, "en_us");
        }

        @Override
        protected void addTranslations() {
            add(ModCreativeTabs.MAIN_TAB_TITLE_KEY, "Terraformoss");

            add(ModItems.MOSS_BALL.get(), "Moss Ball");
            add(ModItems.LARGE_MOSS_BALL.get(), "Large Moss Ball");
            add(ModItems.DENSE_MOSS_BALL.get(), "Dense Moss Ball");
            add(ModItems.ULTRA_DENSE_MOSS_BALL.get(), "Ultra-dense Moss Ball");
            add(ModItems.INDUSTRIAL_MOSS_BALL.get(), "Industrial Moss Ball");
            add(ModItems.SUPERCOMPRESSED_MOSS_BALL.get(), "Supercompressed Moss Ball");

            for (int fold = ModBlocks.MIN_MOSS_STONE_FOLD; fold <= ModBlocks.MAX_MOSS_STONE_FOLD; fold++) {
                add(ModBlocks.mossStone(fold).get(), fold + "-fold Moss Stone");
            }

            add(ModBlocks.MOSS_ORE.get(), "Moss Ore");
            add(ModBlocks.DEEPSLATE_MOSS_ORE.get(), "Deepslate Moss Ore");
            add(ModBlocks.DENSE_MOSS_ORE.get(), "Dense Moss Ore");
            add(ModBlocks.DEEPSLATE_DENSE_MOSS_ORE.get(), "Deepslate Dense Moss Ore");
            add(ModBlocks.INDUSTRIAL_MOSS_ORE.get(), "Industrial Moss Ore");
            add(ModBlocks.DEEPSLATE_INDUSTRIAL_MOSS_ORE.get(), "Deepslate Industrial Moss Ore");
            add(ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE.get(), "Nether Industrial Moss Ore");

            add(ModItems.MOSS_DUST.get(), "Moss Dust");
            add(ModItems.MOSS_PLATE.get(), "Moss Plate");
            add(ModItems.MOSS_PLATE_2.get(), "Double Moss Plate");
            add(ModItems.MOSS_PLATE_3.get(), "Triple Moss Plate");
            add(ModItems.MOSS_GEAR.get(), "Moss Gear");
            add(ModItems.MOSS_ROD.get(), "Moss Rod");

            add(ModBlocks.MOSS_PRESS.get(), "Moss Press");
            add(ModBlocks.MOSS_GRINDER.get(), "Moss Grinder");
            add(ModBlocks.MOSS_FORMING_TABLE.get(), "Moss Forming Table");
            add(ModBlocks.HAND_CRANK.get(), "Hand Crank");
            add(TranslationKeys.HAND_CRANK_TOO_HUNGRY, "Too hungry to turn the crank (food level %s or more needed)");
            add(TranslationKeys.JEI_INFO_HAND_CRANK_OUTPUT, "Power output: %s per turn (right-click).");
            add(TranslationKeys.JEI_INFO_HAND_CRANK_ATTACH,
                    "Must be attached directly to a processing machine (press, grinder, forming table). It drives only that machine.");
            add(TranslationKeys.JEI_INFO_HAND_CRANK_HUNGER,
                    "Each turn that powers the machine makes you hungry. Needs food level %s or more.");

            add(TranslationKeys.processingState(ProcessingState.NO_INPUT), "Insert material");
            add(TranslationKeys.processingState(ProcessingState.NO_RECIPE), "This material cannot be processed");
            add(TranslationKeys.processingState(ProcessingState.NO_SELECTION), "Select a recipe");
            add(TranslationKeys.processingState(ProcessingState.INSUFFICIENT_INPUT), "Not enough material");
            add(TranslationKeys.processingState(ProcessingState.READY), "Ready for manual processing");
            add(TranslationKeys.processingState(ProcessingState.PROCESSING), "Processing");
            add(TranslationKeys.processingState(ProcessingState.OUTPUT_FULL), "No room in the output slot");
            add(TranslationKeys.GUI_PROCESSING_PROGRESS, "Progress: %s (%s%%)");
            add(TranslationKeys.GUI_WORK_BUTTON, "Work (%s)");
            add(TranslationKeys.GRINDER_JUMP_HINT, "Jump on top of the grinder to process materials.");
            add(TranslationKeys.GUI_RECIPE_SELECT_TITLE, "Recipes");
            add(TranslationKeys.GUI_RECIPE_SELECT_COUNTS, "×%s → ×%s");
            add(TranslationKeys.GUI_RECIPE_SELECT_INPUT, "Input: %s ×%s");
            add(TranslationKeys.GUI_RECIPE_SELECT_OUTPUT, "Output: %s ×%s");
            add(TranslationKeys.GUI_RECIPE_SELECT_MOE, "Required MoE: %s");
            add(TranslationKeys.GUI_RECIPE_SELECT_INSUFFICIENT, "Not enough material");
            add(TranslationKeys.GUI_RECIPE_SELECT_SELECTED, "Selected");

            add(TranslationKeys.jeiCategory(ProcessingKind.PRESSING), "Pressing");
            add(TranslationKeys.jeiCategory(ProcessingKind.GRINDING), "Grinding");
            add(TranslationKeys.jeiCategory(ProcessingKind.FORMING), "Forming");
            add(TranslationKeys.JEI_REQUIRED_MOE, "Required MoE: %s");
        }
    }

    static final class JaJp extends LanguageProvider {
        JaJp(PackOutput output) {
            super(output, Terraformoss.MOD_ID, "ja_jp");
        }

        @Override
        protected void addTranslations() {
            add(ModCreativeTabs.MAIN_TAB_TITLE_KEY, "Terraformoss");

            add(ModItems.MOSS_BALL.get(), "苔玉");
            add(ModItems.LARGE_MOSS_BALL.get(), "大苔玉");
            add(ModItems.DENSE_MOSS_BALL.get(), "高密度苔玉");
            add(ModItems.ULTRA_DENSE_MOSS_BALL.get(), "超高密度苔玉");
            add(ModItems.INDUSTRIAL_MOSS_BALL.get(), "工業用苔玉");
            add(ModItems.SUPERCOMPRESSED_MOSS_BALL.get(), "超圧縮苔玉");

            for (int fold = ModBlocks.MIN_MOSS_STONE_FOLD; fold <= ModBlocks.MAX_MOSS_STONE_FOLD; fold++) {
                add(ModBlocks.mossStone(fold).get(), fold + "重苔石");
            }

            add(ModBlocks.MOSS_ORE.get(), "苔鉱石");
            add(ModBlocks.DEEPSLATE_MOSS_ORE.get(), "深層苔鉱石");
            add(ModBlocks.DENSE_MOSS_ORE.get(), "高密度苔鉱石");
            add(ModBlocks.DEEPSLATE_DENSE_MOSS_ORE.get(), "深層高密度苔鉱石");
            add(ModBlocks.INDUSTRIAL_MOSS_ORE.get(), "工業用苔鉱石");
            add(ModBlocks.DEEPSLATE_INDUSTRIAL_MOSS_ORE.get(), "深層工業用苔鉱石");
            add(ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE.get(), "ネザー工業用苔鉱石");

            add(ModItems.MOSS_DUST.get(), "苔粉末");
            add(ModItems.MOSS_PLATE.get(), "苔板");
            add(ModItems.MOSS_PLATE_2.get(), "2重苔板");
            add(ModItems.MOSS_PLATE_3.get(), "3重苔板");
            add(ModItems.MOSS_GEAR.get(), "苔ギア");
            add(ModItems.MOSS_ROD.get(), "苔ロッド");

            add(ModBlocks.MOSS_PRESS.get(), "苔プレス機");
            add(ModBlocks.MOSS_GRINDER.get(), "苔粉砕機");
            add(ModBlocks.MOSS_FORMING_TABLE.get(), "苔成形台");
            add(ModBlocks.HAND_CRANK.get(), "ハンドクランク");
            add(TranslationKeys.HAND_CRANK_TOO_HUNGRY, "空腹でクランクを回せません（満腹度%s以上が必要です）");
            add(TranslationKeys.JEI_INFO_HAND_CRANK_OUTPUT, "動力供給量：1回（右クリック）あたり %s");
            add(TranslationKeys.JEI_INFO_HAND_CRANK_ATTACH,
                    "加工装置（プレス機・粉砕機・成形台）に直接取り付けて使います。取り付けた装置だけを駆動します。");
            add(TranslationKeys.JEI_INFO_HAND_CRANK_HUNGER,
                    "装置に動力を供給するたびに空腹度を消費します。満腹度%s以上が必要です。");

            add(TranslationKeys.processingState(ProcessingState.NO_INPUT), "原料を投入してください");
            add(TranslationKeys.processingState(ProcessingState.NO_RECIPE), "加工できない素材です");
            add(TranslationKeys.processingState(ProcessingState.NO_SELECTION), "加工レシピを選択してください");
            add(TranslationKeys.processingState(ProcessingState.INSUFFICIENT_INPUT), "素材が不足しています");
            add(TranslationKeys.processingState(ProcessingState.READY), "手動で加工できます");
            add(TranslationKeys.processingState(ProcessingState.PROCESSING), "加工中");
            add(TranslationKeys.processingState(ProcessingState.OUTPUT_FULL), "出力スロットに空きがありません");
            add(TranslationKeys.GUI_PROCESSING_PROGRESS, "加工進捗：%s（%s%%）");
            add(TranslationKeys.GUI_WORK_BUTTON, "作業する（%s）");
            add(TranslationKeys.GRINDER_JUMP_HINT, "粉砕機の上でジャンプすると加工が進みます。");
            add(TranslationKeys.GUI_RECIPE_SELECT_TITLE, "加工レシピ");
            add(TranslationKeys.GUI_RECIPE_SELECT_COUNTS, "×%s → ×%s");
            add(TranslationKeys.GUI_RECIPE_SELECT_INPUT, "入力：%s ×%s");
            add(TranslationKeys.GUI_RECIPE_SELECT_OUTPUT, "出力：%s ×%s");
            add(TranslationKeys.GUI_RECIPE_SELECT_MOE, "必要MoE：%s");
            add(TranslationKeys.GUI_RECIPE_SELECT_INSUFFICIENT, "素材が不足しています");
            add(TranslationKeys.GUI_RECIPE_SELECT_SELECTED, "選択中");

            add(TranslationKeys.jeiCategory(ProcessingKind.PRESSING), "プレス加工");
            add(TranslationKeys.jeiCategory(ProcessingKind.GRINDING), "粉砕加工");
            add(TranslationKeys.jeiCategory(ProcessingKind.FORMING), "成形加工");
            add(TranslationKeys.JEI_REQUIRED_MOE, "必要MoE：%s");
        }
    }
}
