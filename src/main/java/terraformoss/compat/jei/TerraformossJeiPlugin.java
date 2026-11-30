package terraformoss.compat.jei;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.ItemLike;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.client.screen.ProcessingScreen;
import terraformoss.content.block.HandCrankBlock;
import terraformoss.core.energy.MoeUnits;
import terraformoss.menu.ProcessingMenu;
import terraformoss.recipe.ProcessingKind;
import terraformoss.registry.ModItems;
import terraformoss.registry.ModMenus;

/**
 * JEI entry point. Discovered and loaded by JEI only (client side), so nothing else in Terraformoss may
 * reference classes in this package. Terraformoss therefore runs without JEI and on dedicated servers.
 *
 * <p>Vanilla crafting recipes need no code here. Machines are listed in {@link #MACHINES}: each gets its kind's
 * category, the recipes from the client RecipeManager (same objects the machines use), the machine as
 * catalyst, and a click area on the arrow of its GUI.
 */
@JeiPlugin
public final class TerraformossJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = Terraformoss.id("jei_plugin");

    /** A machine: its kind, its item (category icon + catalyst), its menu, and an optional operation hint key. */
    private record Machine(ProcessingKind kind, Supplier<? extends ItemLike> item,
                           Supplier<? extends MenuType<?>> menu, @Nullable String hintKey) {
    }

    private static final List<Machine> MACHINES = List.of(
            new Machine(ProcessingKind.PRESSING, ModItems.MOSS_PRESS, ModMenus.MOSS_PRESS, null),
            new Machine(ProcessingKind.GRINDING, ModItems.MOSS_GRINDER, ModMenus.MOSS_GRINDER,
                    TranslationKeys.GRINDER_JUMP_HINT),
            new Machine(ProcessingKind.FORMING, ModItems.MOSS_FORMING_TABLE, ModMenus.MOSS_FORMING_TABLE, null));

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        for (Machine machine : MACHINES) {
            registration.addRecipeCategories(new ProcessingRecipeCategory(guiHelper, machine.kind(),
                    machine.item().get(), machine.hintKey() != null ? Component.translatable(machine.hintKey()) : null));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        for (ProcessingKind kind : ProcessingKind.values()) {
            registration.addRecipes(ProcessingRecipeCategory.type(kind),
                    level.getRecipeManager().getAllRecipesFor(kind.recipeType()));
        }
        // Hand crank: its crafting recipe is shown by JEI automatically; this adds an information page.
        registration.addIngredientInfo(ModItems.HAND_CRANK.get(),
                Component.translatable(TranslationKeys.JEI_INFO_HAND_CRANK_OUTPUT, MoeUnits.format(HandCrankBlock.MOE_PER_TURN)),
                Component.translatable(TranslationKeys.JEI_INFO_HAND_CRANK_ATTACH),
                Component.translatable(TranslationKeys.JEI_INFO_HAND_CRANK_HUNGER, HandCrankBlock.MIN_FOOD_LEVEL));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (Machine machine : MACHINES) {
            registration.addRecipeCatalyst(machine.item().get(), ProcessingRecipeCategory.type(machine.kind()));
        }
    }

    /** All machines share ProcessingScreen, so the arrow's category is chosen from the screen's menu type. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(ProcessingScreen.class, new IGuiContainerHandler<>() {
            /** Keeps JEI's overlay clear of the recipe selection panel. */
            @Override
            public List<Rect2i> getGuiExtraAreas(ProcessingScreen screen) {
                return screen.getExtraAreas();
            }

            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(ProcessingScreen screen, double mouseX,
                                                                      double mouseY) {
                MenuType<?> menuType = screen.getMenu().getType();
                return MACHINES.stream()
                        .filter(machine -> machine.menu().get() == menuType)
                        .map(machine -> IGuiClickableArea.createBasic(ProcessingMenu.ARROW_X, ProcessingMenu.ARROW_Y,
                                ProcessingMenu.ARROW_WIDTH, ProcessingMenu.ARROW_HEIGHT,
                                ProcessingRecipeCategory.type(machine.kind())))
                        .toList();
            }
        });
    }
}
