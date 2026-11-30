package terraformoss.client.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import terraformoss.Terraformoss;
import terraformoss.TranslationKeys;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.environment.EnvironmentTexts;
import terraformoss.network.EnvironmentSyncPayload;

/**
 * GUI layer {@code terraformoss:environment_hud}: temperature and humidity at the player's position, top left.
 * Only draws the values last received from the server — no environment calculation while rendering.
 */
public final class EnvironmentHud {
    public static final ResourceLocation ID = Terraformoss.id("environment_hud");
    private static final int X = 8;
    private static final int Y = 8;
    private static final int LINE_HEIGHT = 12;
    private static final int COLOR = 0xFFFFFF;

    private EnvironmentHud() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ClientEnvironmentState.isHudEnabled() || minecraft.player == null || minecraft.level == null
                || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()
                || minecraft.screen != null) {
            return;
        }
        EnvironmentSyncPayload environment = ClientEnvironmentState.latest();
        graphics.drawString(minecraft.font, Component.translatable(TranslationKeys.HUD_TITLE), X, Y, COLOR, true);
        if (environment == null || !environment.valid()) {
            graphics.drawString(minecraft.font, Component.translatable(TranslationKeys.ENV_UNAVAILABLE),
                    X, Y + LINE_HEIGHT, COLOR, true);
            return;
        }
        graphics.drawString(minecraft.font, Component.translatable(TranslationKeys.ENV_TEMPERATURE,
                EnvironmentTexts.name(TemperatureLevel.of(environment.temperature()))), X, Y + LINE_HEIGHT, COLOR, true);
        graphics.drawString(minecraft.font, Component.translatable(TranslationKeys.ENV_HUMIDITY,
                EnvironmentTexts.name(HumidityLevel.of(environment.humidity()))), X, Y + 2 * LINE_HEIGHT, COLOR, true);
    }
}
