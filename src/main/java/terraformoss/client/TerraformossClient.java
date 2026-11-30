package terraformoss.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.client.hud.ClientEnvironmentState;
import terraformoss.client.hud.EnvironmentHud;
import terraformoss.client.renderer.HeldItemRenderer;
import terraformoss.client.screen.ProcessingScreen;
import terraformoss.menu.ProcessingMenu;
import terraformoss.registry.ModBlockEntities;
import terraformoss.registry.ModMenus;

/**
 * Client-only registrations and events (mod bus and game bus; NeoForge routes each event by its type).
 * Never referenced from common code (loaded only on the physical client).
 */
@EventBusSubscriber(modid = Terraformoss.MOD_ID, value = Dist.CLIENT)
public final class TerraformossClient {
    /** Toggles the environment HUD (default key H, rebindable in Controls). */
    public static final KeyMapping TOGGLE_ENVIRONMENT_HUD = new KeyMapping(TranslationKeys.KEY_TOGGLE_ENVIRONMENT_HUD,
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, TranslationKeys.KEY_CATEGORY);

    private TerraformossClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.MOSS_PRESS.get(), TerraformossClient::withWorkButton);
        event.register(ModMenus.MOSS_FORMING_TABLE.get(), TerraformossClient::withWorkButton);
        event.register(ModMenus.MOSS_GRINDER.get(), TerraformossClient::grinder);
    }

    /** Items on the primitive stations (Phase 7): drying rack shelf top at 9/16, cutting board top at 2/16. */
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.DRYING_RACK.get(),
                context -> new HeldItemRenderer(context, 9.0F / 16.0F));
        event.registerBlockEntityRenderer(ModBlockEntities.CUTTING_BOARD.get(),
                context -> new HeldItemRenderer(context, 2.0F / 16.0F));
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(EnvironmentHud.ID, EnvironmentHud::render);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_ENVIRONMENT_HUD);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (TOGGLE_ENVIRONMENT_HUD.consumeClick()) {
            ClientEnvironmentState.toggleHud();
        }
    }

    /** Values from another world / server must never be shown. */
    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        ClientEnvironmentState.clear();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientEnvironmentState.clear();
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
