package terraformoss.environment;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import terraformoss.core.environment.EnvironmentCalculator.EnvironmentBreakdown;

/**
 * One position's environment, reused for {@link #TTL_TICKS}. Owned by a single machine (a field of its block
 * entity), never persisted, no global map. Changes around the machine become visible after at most the TTL.
 */
public final class EnvironmentCache {
    /** Provisional: 100 ticks ≈ 5 s. */
    public static final long TTL_TICKS = 100;

    @Nullable
    private EnvironmentBreakdown value;
    private long sampledAt;

    public EnvironmentBreakdown get(Level level, BlockPos pos) {
        long now = level.getGameTime();
        if (value == null || now < sampledAt || now - sampledAt >= TTL_TICKS) {
            value = EnvironmentSampler.sample(level, pos);
            sampledAt = now;
        }
        return value;
    }

    public void invalidate() {
        value = null;
    }
}
