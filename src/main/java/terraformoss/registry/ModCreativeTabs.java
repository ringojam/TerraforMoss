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

    /** Order: moss balls → intermediate materials → moss stones (2..16) → ores → machines → power sources. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = CREATIVE_MODE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable(MAIN_TAB_TITLE_KEY))
                    .icon(() -> ModItems.MOSS_BALL.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        ModItems.MOSS_BALLS.forEach(item -> output.accept(item.get()));
                        ModItems.MATERIALS.forEach(item -> output.accept(item.get()));
                        for (int fold = ModBlocks.MIN_MOSS_STONE_FOLD; fold <= ModBlocks.MAX_MOSS_STONE_FOLD; fold++) {
                            output.accept(ModItems.mossStone(fold).get());
                        }
                        ModItems.ORE_ITEMS.forEach(item -> output.accept(item.get()));
                        ModItems.MACHINE_ITEMS.forEach(item -> output.accept(item.get()));
                        output.accept(ModItems.HAND_CRANK.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
