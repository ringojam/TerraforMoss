package terraformoss.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.core.processing.ProcessingState;
import terraformoss.recipe.ProcessingKind;
import terraformoss.registry.BuildingBlocks;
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
            add(ModCreativeTabs.BUILDING_TAB_TITLE_KEY, "Terraformoss - Building Materials");
            BuildingBlocks.entries().forEach(entry -> entry.blocks()
                    .forEach((shape, block) -> add(block.get(), entry.set().englishName(shape))));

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
            add(ModItems.MOSSY_CLAY_DUST.get(), "Mossy Clay Dust");
            add(ModItems.LEAF_MOLD_DUST.get(), "Leaf Mold Dust");
            add(ModItems.LARGE_MOSS_PLATE.get(), "Large Moss Plate");
            add(ModItems.HAMMER.get(), "Moss Hammer");
            add(ModBlocks.MOSSY_CLAY.get(), "Mossy Clay");
            add(ModBlocks.ALTERED_MOSSY_CLAY.get(), "Altered Mossy Clay");
            add(ModBlocks.MOSS_ATTACHED_DIRT.get(), "Moss-Attached Dirt");
            add(ModBlocks.LEAF_MOLD.get(), "Leaf Mold");
            add(TranslationKeys.JEI_ENVIRONMENTAL_TRANSFORMATION, "Environmental Transformation");
            add(ModBlocks.DRYING_RACK.get(), "Drying Rack");
            add(ModBlocks.CUTTING_BOARD.get(), "Cutting Board");
            add(ModItems.KNIFE.get(), "Knife");
            add(ModItems.MOSS_FIBER.get(), "Moss Fiber");
            add(ModItems.DRIED_MOSS_FIBER.get(), "Dried Moss Fiber");
            add(ModItems.DRIED_PLANKS.get(), "Dried Planks");
            add(TranslationKeys.JEI_DRYING, "Drying");
            add(TranslationKeys.JEI_CUTTING, "Cutting");
            add(TranslationKeys.JEI_DRYING_RANDOM_TICK, "Dries on the drying rack (random tick)");
            add(TranslationKeys.JEI_DRYING_AVERAGE, "Average drying time: about %s s");
            add(TranslationKeys.JEI_CUTTING_TOOL, "Right-click the board holding the tool (middle slot)");
            add(TranslationKeys.JEI_CUTTING_TOOL_DAMAGE, "Tool durability used: %s");
            add(TranslationKeys.JEI_ENVIRONMENTAL_RANDOM_TICK, "Natural transformation (random tick)");
            add(TranslationKeys.JEI_ENVIRONMENTAL_CHANCE, "Chance: %s%%");
            add(TranslationKeys.JEI_ENVIRONMENTAL_AVERAGE, "Average time: about %s s");
            add(TranslationKeys.JEI_ENVIRONMENTAL_AVERAGE_NOTE,
                    "Theoretical mean at randomTickSpeed %s and 20 TPS while the block is in a random-ticked area. Not guaranteed.");
            add(TranslationKeys.JEI_INFO_LEAF_MOLD_DROPS, "Breaking it normally drops Leaf Mold Dust.");
            add(TranslationKeys.JEI_INFO_LEAF_MOLD_SILK_TOUCH, "Silk Touch is required to collect the Leaf Mold block itself.");
            add(TranslationKeys.JEI_INFO_HAMMER_MINING, "Mines like a stone pickaxe (same speed and mining level).");
            add(TranslationKeys.JEI_INFO_HAMMER_OBSIDIAN,
                    "Breaks %s very quickly (it still does not drop, as with a stone pickaxe).");
            add(TranslationKeys.JEI_INFO_HAMMER_CRAFTING, "Used as a tool in crafting recipes; it is returned after crafting.");
            add(TranslationKeys.JEI_INFO_HAMMER_DURABILITY,
                    "Each craft uses %s durability. The hammer breaks when it runs out.");
            add(TranslationKeys.JEI_INFO_HAMMER_NO_REPAIR, "It cannot be repaired (anvil, crafting, grindstone, Mending).");
            add(TranslationKeys.JEI_INFO_HAMMER_MOSS_ORE, "Crushing %s with it drops more Moss Balls (%s–%s before Fortune).");
            add(TranslationKeys.JEI_INFO_HAMMER_MOSS_BLOCK, "Breaking a %s with it drops %s–%s Moss Balls instead of the block (not with Silk Touch).");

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
            add(TranslationKeys.processingState(ProcessingState.ENVIRONMENT_UNSATISFIED), "Environment condition not met");
            add(TranslationKeys.RANGE_BETWEEN, "%s – %s");
            add(TranslationKeys.RANGE_AT_LEAST, "%s or higher");
            add(TranslationKeys.RANGE_AT_MOST, "%s or lower");
            add(TranslationKeys.ENV_TEMPERATURE, "Temperature: %s");
            add(TranslationKeys.ENV_HUMIDITY, "Humidity: %s");
            add(TranslationKeys.ENV_REQUIRED_TEMPERATURE, "Required temperature: %s");
            add(TranslationKeys.ENV_REQUIRED_HUMIDITY, "Required humidity: %s");
            add(TranslationKeys.ENV_UNAVAILABLE, "Temperature / humidity: unavailable");
            add(TranslationKeys.GUI_ENVIRONMENT, "Temperature: %s  Humidity: %s");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.FREEZING.id()), "Freezing");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.COLD.id()), "Cold");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.COOL.id()), "Cool");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.NORMAL.id()), "Normal");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.WARM.id()), "Warm");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.HOT.id()), "Hot");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.SCORCHING.id()), "Scorching");
            add(TranslationKeys.humidityLevel(HumidityLevel.ARID.id()), "Arid");
            add(TranslationKeys.humidityLevel(HumidityLevel.DRY.id()), "Dry");
            add(TranslationKeys.humidityLevel(HumidityLevel.NORMAL.id()), "Normal");
            add(TranslationKeys.humidityLevel(HumidityLevel.HUMID.id()), "Humid");
            add(TranslationKeys.humidityLevel(HumidityLevel.SATURATED.id()), "Saturated");
            add(TranslationKeys.COMMAND_HEADER, "Environment at (%s, %s, %s)");
            add(TranslationKeys.COMMAND_BIOME, "Biome: %s");
            add(TranslationKeys.COMMAND_DIMENSION_BASE, "Base climate from dimension: %s");
            add(TranslationKeys.COMMAND_BASE_TEMPERATURE, "Base temperature: %s");
            add(TranslationKeys.COMMAND_BASE_HUMIDITY, "Base humidity: %s");
            add(TranslationKeys.COMMAND_HEATING, "Heating: %s steps");
            add(TranslationKeys.COMMAND_COOLING, "Cooling: %s steps");
            add(TranslationKeys.COMMAND_HUMIDIFYING, "Humidification: %s steps");
            add(TranslationKeys.COMMAND_DRYING, "Drying: %s steps");
            add(TranslationKeys.COMMAND_WEATHER, "Weather: %s steps");
            add(TranslationKeys.COMMAND_RESULT, "Temperature: %s  Humidity: %s");
            add(TranslationKeys.COMMAND_INCOMPLETE, "Part of the range is not loaded: values are incomplete.");
            add(TranslationKeys.COMMAND_NOT_LOADED, "(%s, %s, %s) is not loaded.");
            add(TranslationKeys.HUD_TITLE, "Terraformoss");
            add(TranslationKeys.KEY_CATEGORY, "Terraformoss");
            add(TranslationKeys.KEY_TOGGLE_ENVIRONMENT_HUD, "Toggle environment HUD");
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
            add(ModCreativeTabs.BUILDING_TAB_TITLE_KEY, "Terraformoss - 建材");
            BuildingBlocks.entries().forEach(entry -> entry.blocks()
                    .forEach((shape, block) -> add(block.get(), entry.set().japaneseName(shape))));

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
            add(ModItems.MOSSY_CLAY_DUST.get(), "苔粘土粉末");
            add(ModItems.LEAF_MOLD_DUST.get(), "腐葉土の粉");
            add(ModItems.LARGE_MOSS_PLATE.get(), "大苔板");
            add(ModItems.HAMMER.get(), "苔ハンマー");
            add(ModBlocks.MOSSY_CLAY.get(), "苔むした粘土");
            add(ModBlocks.ALTERED_MOSSY_CLAY.get(), "変質した苔むした粘土");
            add(ModBlocks.MOSS_ATTACHED_DIRT.get(), "付着した土");
            add(ModBlocks.LEAF_MOLD.get(), "腐葉土");
            add(TranslationKeys.JEI_ENVIRONMENTAL_TRANSFORMATION, "環境変質");
            add(ModBlocks.DRYING_RACK.get(), "乾燥棚");
            add(ModBlocks.CUTTING_BOARD.get(), "切断台");
            add(ModItems.KNIFE.get(), "ナイフ");
            add(ModItems.MOSS_FIBER.get(), "苔繊維");
            add(ModItems.DRIED_MOSS_FIBER.get(), "乾燥苔繊維");
            add(ModItems.DRIED_PLANKS.get(), "乾燥木材");
            add(TranslationKeys.JEI_DRYING, "乾燥");
            add(TranslationKeys.JEI_CUTTING, "切断");
            add(TranslationKeys.JEI_DRYING_RANDOM_TICK, "乾燥棚に置いて自然乾燥（Random Tick）");
            add(TranslationKeys.JEI_DRYING_AVERAGE, "平均乾燥時間の目安：約%s秒");
            add(TranslationKeys.JEI_CUTTING_TOOL, "中央の工具を持って切断台を右クリック");
            add(TranslationKeys.JEI_CUTTING_TOOL_DAMAGE, "工具の耐久値消費：%s");
            add(TranslationKeys.JEI_ENVIRONMENTAL_RANDOM_TICK, "自然変質（Random Tick）");
            add(TranslationKeys.JEI_ENVIRONMENTAL_CHANCE, "変質確率：%s%%");
            add(TranslationKeys.JEI_ENVIRONMENTAL_AVERAGE, "平均変質時間の目安：約%s秒");
            add(TranslationKeys.JEI_ENVIRONMENTAL_AVERAGE_NOTE,
                    "randomTickSpeed %s・20 TPS で、ブロックが Random Tick の対象範囲にある場合の理論値です。保証値ではありません。");
            add(TranslationKeys.JEI_INFO_LEAF_MOLD_DROPS, "通常破壊すると腐葉土の粉を得ます。");
            add(TranslationKeys.JEI_INFO_LEAF_MOLD_SILK_TOUCH, "腐葉土そのものを回収するにはシルクタッチが必要です。");
            add(TranslationKeys.JEI_INFO_HAMMER_MINING, "石のツルハシ相当の採掘能力（採掘速度・採掘レベル）を持ちます。");
            add(TranslationKeys.JEI_INFO_HAMMER_OBSIDIAN, "%sを高速で破壊できます（石のツルハシと同じく、回収はできません）。");
            add(TranslationKeys.JEI_INFO_HAMMER_CRAFTING, "クラフト加工の道具として使えます。クラフト後もハンマーは手元に残ります。");
            add(TranslationKeys.JEI_INFO_HAMMER_DURABILITY, "クラフト加工1回ごとに耐久値を%s消費し、尽きると壊れます。");
            add(TranslationKeys.JEI_INFO_HAMMER_NO_REPAIR, "修理できません（金床・クラフト・砥石・修繕のいずれも不可）。");
            add(TranslationKeys.JEI_INFO_HAMMER_MOSS_ORE, "%sを砕くと苔玉のドロップが増えます（幸運なしで%s～%s個）。");
            add(TranslationKeys.JEI_INFO_HAMMER_MOSS_BLOCK, "%sを壊すと、ブロックの代わりに苔玉が%s～%s個落ちます（シルクタッチ時を除く）。");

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
            add(TranslationKeys.processingState(ProcessingState.ENVIRONMENT_UNSATISFIED), "環境条件を満たしていません");
            add(TranslationKeys.RANGE_BETWEEN, "%s～%s");
            add(TranslationKeys.RANGE_AT_LEAST, "%s以上");
            add(TranslationKeys.RANGE_AT_MOST, "%s以下");
            add(TranslationKeys.ENV_TEMPERATURE, "温度：%s");
            add(TranslationKeys.ENV_HUMIDITY, "湿度：%s");
            add(TranslationKeys.ENV_REQUIRED_TEMPERATURE, "必要温度：%s");
            add(TranslationKeys.ENV_REQUIRED_HUMIDITY, "必要湿度：%s");
            add(TranslationKeys.ENV_UNAVAILABLE, "温度・湿度：取得不能");
            add(TranslationKeys.GUI_ENVIRONMENT, "温度：%s　湿度：%s");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.FREEZING.id()), "極寒");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.COLD.id()), "低温");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.COOL.id()), "冷涼");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.NORMAL.id()), "常温");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.WARM.id()), "温暖");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.HOT.id()), "高温");
            add(TranslationKeys.temperatureLevel(TemperatureLevel.SCORCHING.id()), "極高温");
            add(TranslationKeys.humidityLevel(HumidityLevel.ARID.id()), "極乾燥");
            add(TranslationKeys.humidityLevel(HumidityLevel.DRY.id()), "乾燥");
            add(TranslationKeys.humidityLevel(HumidityLevel.NORMAL.id()), "普通");
            add(TranslationKeys.humidityLevel(HumidityLevel.HUMID.id()), "多湿");
            add(TranslationKeys.humidityLevel(HumidityLevel.SATURATED.id()), "高湿");
            add(TranslationKeys.COMMAND_HEADER, "(%s, %s, %s) の環境");
            add(TranslationKeys.COMMAND_BIOME, "バイオーム：%s");
            add(TranslationKeys.COMMAND_DIMENSION_BASE, "基本環境値はディメンションから：%s");
            add(TranslationKeys.COMMAND_BASE_TEMPERATURE, "基本温度：%s");
            add(TranslationKeys.COMMAND_BASE_HUMIDITY, "基本湿度：%s");
            add(TranslationKeys.COMMAND_HEATING, "加熱：%s段階");
            add(TranslationKeys.COMMAND_COOLING, "冷却：%s段階");
            add(TranslationKeys.COMMAND_HUMIDIFYING, "加湿：%s段階");
            add(TranslationKeys.COMMAND_DRYING, "乾燥：%s段階");
            add(TranslationKeys.COMMAND_WEATHER, "天候：%s段階");
            add(TranslationKeys.COMMAND_RESULT, "温度：%s　湿度：%s");
            add(TranslationKeys.COMMAND_INCOMPLETE, "判定範囲の一部が未ロードのため、値は不完全です。");
            add(TranslationKeys.COMMAND_NOT_LOADED, "(%s, %s, %s) はロードされていません。");
            add(TranslationKeys.HUD_TITLE, "Terraformoss");
            add(TranslationKeys.KEY_CATEGORY, "Terraformoss");
            add(TranslationKeys.KEY_TOGGLE_ENVIRONMENT_HUD, "環境HUDの表示切り替え");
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
