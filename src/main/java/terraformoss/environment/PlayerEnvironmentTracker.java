package terraformoss.environment;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import terraformoss.Terraformoss;
import terraformoss.core.environment.EnvironmentCalculator.EnvironmentBreakdown;
import terraformoss.network.EnvironmentSyncPayload;

/**
 * Sends each player the environment at {@code player.blockPosition()} for the HUD (server side). Uses the same
 * {@link EnvironmentSampler} as machines and the command — no HUD-specific calculation or world scan.
 *
 * <p>At most every {@link #INTERVAL_TICKS} per player; a packet is only sent when the values changed. Login,
 * respawn and dimension change force a fresh send. The last sent value per online player is kept in memory only
 * and dropped on logout.
 */
@EventBusSubscriber(modid = Terraformoss.MOD_ID)
public final class PlayerEnvironmentTracker {
    /** Provisional: sample every 10 ticks. */
    public static final int INTERVAL_TICKS = 10;

    private static final Map<UUID, EnvironmentSyncPayload> LAST_SENT = new HashMap<>();

    private PlayerEnvironmentTracker() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % INTERVAL_TICKS == 0) {
            update(player, false);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player, true);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player, true);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            update(player, true);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_SENT.remove(event.getEntity().getUUID());
    }

    /** Computes the payload for {@code player} (shared with tests). */
    public static EnvironmentSyncPayload compute(ServerPlayer player) {
        EnvironmentBreakdown environment = EnvironmentSampler.sample(player.level(), player.blockPosition());
        return new EnvironmentSyncPayload(environment.result().temperature().value(),
                environment.result().humidity().value(), environment.complete());
    }

    private static void update(ServerPlayer player, boolean force) {
        EnvironmentSyncPayload payload = compute(player);
        if (force || !payload.equals(LAST_SENT.get(player.getUUID()))) {
            LAST_SENT.put(player.getUUID(), payload);
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
