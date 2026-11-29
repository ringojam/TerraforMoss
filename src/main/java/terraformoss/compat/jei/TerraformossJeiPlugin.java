package terraformoss.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import terraformoss.Terraformoss;
import terraformoss.dev.DevContent;

/**
 * JEI entry point. Discovered and loaded by JEI only (client side), so nothing else in Terraformoss may
 * reference classes in this package. Terraformoss therefore runs without JEI and on dedicated servers.
 *
 * <p>Vanilla crafting recipes (e.g. moss balls → moss block) need no code here: JEI shows them automatically.
 */
@JeiPlugin
public final class TerraformossJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = Terraformoss.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (DevContent.ENABLED) {
            registration.addRecipeCategories(new DevProcessingCategory(registration.getJeiHelpers().getGuiHelper()));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        if (DevContent.ENABLED) {
            // Same RecipeHolder instances the game uses — recipe contents are not duplicated for JEI.
            registration.addRecipes(DevProcessingCategory.TYPE,
                    level.getRecipeManager().getAllRecipesFor(DevContent.DEV_PROCESSING_TYPE.get()));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (DevContent.ENABLED) {
            // Placeholder catalyst: the dev category has no machine. Real categories use their machine block.
            registration.addRecipeCatalyst(Items.CRAFTING_TABLE, DevProcessingCategory.TYPE);
        }
    }
}
