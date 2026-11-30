package terraformoss.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Terraformoss.MOD_ID);

    public static final String MAIN_TAB_TITLE_KEY = "itemGroup." + Terraformoss.MOD_ID;
    public static final String BUILDING_TAB_TITLE_KEY = "itemGroup." + Terraformoss.MOD_ID + ".building";

    /**
     * Order: moss balls → intermediate materials → tools → moss stones (2..16) → environment blocks → ores →
     * machines → power sources.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = CREATIVE_MODE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable(MAIN_TAB_TITLE_KEY))
                    .icon(() -> ModItems.MOSS_BALL.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        ModItems.MOSS_BALLS.forEach(item -> output.accept(item.get()));
                        ModItems.MATERIALS.forEach(item -> output.accept(item.get()));
                        output.accept(ModItems.HAMMER.get());
                        output.accept(ModItems.KNIFE.get());
                        for (int fold = ModBlocks.MIN_MOSS_STONE_FOLD; fold <= ModBlocks.MAX_MOSS_STONE_FOLD; fold++) {
                            output.accept(ModItems.mossStone(fold).get());
                        }
                        ModItems.ENVIRONMENT_BLOCK_ITEMS.forEach(item -> output.accept(item.get()));
                        ModItems.ORE_ITEMS.forEach(item -> output.accept(item.get()));
                        ModItems.MACHINE_ITEMS.forEach(item -> output.accept(item.get()));
                        output.accept(ModItems.HAND_CRANK.get());
                        ModItems.STATION_ITEMS.forEach(item -> output.accept(item.get()));
                    })
                    .build());

    /**
     * Building materials (Phase B1), right after the main tab. Order: marble → coloured bricks → cork → concrete
     * tiles; within a material: block, stairs, slab, wall / sheet. Not added to the main or any vanilla tab.
     */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BUILDING = CREATIVE_MODE_TABS.register(
            "building", () -> CreativeModeTab.builder()
                    .title(Component.translatable(BUILDING_TAB_TITLE_KEY))
                    .icon(() -> BuildingBlocks.MARBLE_BRICKS.base().get().asItem().getDefaultInstance())
                    .withTabsBefore(MAIN.getKey())
                    .displayItems((parameters, output) -> BuildingBlocks.entries()
                            .forEach(entry -> entry.blocks().values().forEach(block -> output.accept(block.get()))))
                    .build());

    private ModCreativeTabs() {
    }
}
