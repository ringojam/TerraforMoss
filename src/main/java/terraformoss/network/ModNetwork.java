package terraformoss.network;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import terraformoss.Terraformoss;
import terraformoss.client.hud.ClientEnvironmentState;
import terraformoss.content.blockentity.ProcessingBlockEntity;
import terraformoss.menu.ProcessingMenu;

/** Custom payloads. Handlers run on the main thread (NeoForge default). */
@EventBusSubscriber(modid = Terraformoss.MOD_ID)
public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    private ModNetwork() {
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION)
                .playToServer(SelectRecipePayload.TYPE, SelectRecipePayload.STREAM_CODEC,
                        (payload, context) -> handleSelectRecipe(context.player(), payload))
                // Handled on the client only; ClientEnvironmentState has no client-only dependencies.
                .playToClient(EnvironmentSyncPayload.TYPE, EnvironmentSyncPayload.STREAM_CODEC,
                        (payload, context) -> ClientEnvironmentState.update(payload));
    }

    /**
     * Server side validation of a recipe selection request. The player must have exactly that processing menu
     * open, be allowed to use it (not a spectator, still in range); the machine then checks that the recipe
     * exists, is of its kind and accepts the current input ({@link ProcessingBlockEntity#selectRecipe}).
     *
     * @return whether the selection was applied
     */
    public static boolean handleSelectRecipe(Player player, SelectRecipePayload payload) {
        if (player.isSpectator()
                || player.containerMenu.containerId != payload.containerId()
                || !(player.containerMenu instanceof ProcessingMenu menu)
                || !menu.stillValid(player)) {
            return false;
        }
        ProcessingBlockEntity machine = menu.getBlockEntity();
        if (machine == null || !machine.selectRecipe(payload.recipeId())) {
            return false;
        }
        menu.broadcastChanges();
        return true;
    }
}
