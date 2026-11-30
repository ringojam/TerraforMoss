package terraformoss.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;
import terraformoss.menu.ProcessingMenu;
import terraformoss.recipe.ProcessingKind;

/** One MenuType per machine (screen mode / JEI click area can differ), all using {@link ProcessingMenu}. */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, Terraformoss.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<ProcessingMenu>> MOSS_PRESS = MENU_TYPES.register(
            "moss_press", () -> new MenuType<>(
                    (id, inventory) -> new ProcessingMenu(ModMenus.MOSS_PRESS.get(), id, inventory,
                            ProcessingKind.PRESSING),
                    FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<ProcessingMenu>> MOSS_GRINDER = MENU_TYPES.register(
            "moss_grinder", () -> new MenuType<>(
                    (id, inventory) -> new ProcessingMenu(ModMenus.MOSS_GRINDER.get(), id, inventory,
                            ProcessingKind.GRINDING),
                    FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<ProcessingMenu>> MOSS_FORMING_TABLE = MENU_TYPES.register(
            "moss_forming_table", () -> new MenuType<>(
                    (id, inventory) -> new ProcessingMenu(ModMenus.MOSS_FORMING_TABLE.get(), id, inventory,
                            ProcessingKind.FORMING),
                    FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {
    }
}
