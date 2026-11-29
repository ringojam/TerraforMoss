package terraformoss.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;
import terraformoss.Terraformoss;
import terraformoss.dev.DevContent;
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

            // Development-only verification category
            add(DevContent.JEI_CATEGORY_TITLE_KEY, "[DEV] Processing Recipe Verification");
            add(DevContent.JEI_PROCESSING_TIME_KEY, "%s ticks (%s s)");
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

            add(DevContent.JEI_CATEGORY_TITLE_KEY, "[開発用] 加工レシピ検証");
            add(DevContent.JEI_PROCESSING_TIME_KEY, "%s tick（%s 秒）");
        }
    }
}
