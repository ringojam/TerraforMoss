package terraformoss.client.hud;

import javax.annotation.Nullable;
import terraformoss.network.EnvironmentSyncPayload;

/**
 * Latest environment received from the server, in memory only (client side). Deliberately free of client-only
 * Minecraft classes, so the payload handler that references it is harmless on a dedicated server (where it is
 * never called anyway).
 */
public final class ClientEnvironmentState {
    @Nullable
    private static volatile EnvironmentSyncPayload latest;
    /** HUD visibility (toggled by key binding, on by default, not saved). */
    private static volatile boolean hudEnabled = true;

    private ClientEnvironmentState() {
    }

    public static void update(EnvironmentSyncPayload payload) {
        latest = payload;
    }

    /** Called when joining or leaving a world: old values must not be shown. */
    public static void clear() {
        latest = null;
    }

    @Nullable
    public static EnvironmentSyncPayload latest() {
        return latest;
    }

    public static boolean isHudEnabled() {
        return hudEnabled;
    }

    public static void toggleHud() {
        hudEnabled = !hudEnabled;
    }
}
