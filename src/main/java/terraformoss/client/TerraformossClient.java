package terraformoss.client;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.client.screen.ProcessingScreen;
import terraformoss.menu.ProcessingMenu;
import terraformoss.registry.ModMenus;

/** Client-only registrations. Never referenced from common code (loaded only on the physical client). */
@EventBusSubscriber(modid = Terraformoss.MOD_ID, value = Dist.CLIENT)
public final class TerraformossClient {
    private TerraformossClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.MOSS_PRESS.get(), TerraformossClient::withWorkButton);
        event.register(ModMenus.MOSS_FORMING_TABLE.get(), TerraformossClient::withWorkButton);
        event.register(ModMenus.MOSS_GRINDER.get(), TerraformossClient::grinder);
    }

    // Non-overloaded factories: register() cannot infer its Screen & MenuAccess type from an overloaded constructor.

    private static ProcessingScreen withWorkButton(ProcessingMenu menu, Inventory inventory, Component title) {
        return new ProcessingScreen(menu, inventory, title);
    }

    /** Tier 1 grinder: powered by jumping, so no work button — the operation hint is shown instead. */
    private static ProcessingScreen grinder(ProcessingMenu menu, Inventory inventory, Component title) {
        return new ProcessingScreen(menu, inventory, title, Component.translatable(TranslationKeys.GRINDER_JUMP_HINT));
    }
}
