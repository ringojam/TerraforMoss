package terraformoss.environment;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import terraformoss.core.environment.EnvironmentCalculator;
import terraformoss.core.environment.EnvironmentCalculator.EnvironmentBreakdown;
import terraformoss.core.environment.EnvironmentCalculator.SourceEffect;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.TemperatureLevel;

/**
 * Reads the environment of one position from the world (biome / dimension, nearby blocks and fluids, rain) and
 * hands it to {@link EnvironmentCalculator}. Shared by machines, the environment command and the player HUD;
 * machines should go through their {@link EnvironmentCache}.
 *
 * <p>Never loads chunks: positions in unloaded chunks are skipped and the result is marked incomplete. Positions
 * outside the build height count as empty (not as incomplete).
 */
public final class EnvironmentSampler {
    // Provisional dimension climates (other dimensions use their biomes).
    public static final TemperatureLevel NETHER_TEMPERATURE = TemperatureLevel.HOT;
    public static final HumidityLevel NETHER_HUMIDITY = HumidityLevel.ARID;
    public static final TemperatureLevel END_TEMPERATURE = TemperatureLevel.COOL;
    public static final HumidityLevel END_HUMIDITY = HumidityLevel.DRY;

    private EnvironmentSampler() {
    }

    public static EnvironmentBreakdown sample(Level level, BlockPos center) {
        if (!level.isLoaded(center)) {
            return new EnvironmentCalculator.Builder(TemperatureLevel.NORMAL, HumidityLevel.NORMAL).incomplete().build();
        }
        EnvironmentCalculator.Builder builder = base(level, center);
        int range = EnvironmentCalculator.RANGE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -range; dx <= range; dx++) {
            for (int dy = -range; dy <= range; dy++) {
                for (int dz = -range; dz <= range; dz++) {
                    int distance = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (distance == 0 || distance > range) {
                        continue;
                    }
                    pos.setWithOffset(center, dx, dy, dz);
                    if (level.isOutsideBuildHeight(pos)) {
                        continue;
                    }
                    if (!level.isLoaded(pos)) {
                        builder.incomplete();
                        continue;
                    }
                    SourceEffect effect = EnvironmentSources.effectAt(level, pos);
                    if (effect != SourceEffect.NONE) {
                        builder.source(effect, distance);
                    }
                }
            }
        }
        // A machine block itself blocks the rain check, so the space above it counts as well.
        return builder.rain(level.isRainingAt(center) || level.isRainingAt(center.above())).build();
    }

    /** Dimension base for the Nether / End, otherwise the biome climate (after NeoForge biome modifiers). */
    private static EnvironmentCalculator.Builder base(Level level, BlockPos center) {
        if (level.dimension() == Level.NETHER) {
            return new EnvironmentCalculator.Builder(NETHER_TEMPERATURE, NETHER_HUMIDITY);
        }
        if (level.dimension() == Level.END) {
            return new EnvironmentCalculator.Builder(END_TEMPERATURE, END_HUMIDITY);
        }
        Biome.ClimateSettings climate = level.getBiome(center).value().getModifiedClimateSettings();
        return new EnvironmentCalculator.Builder(EnvironmentCalculator.temperatureOf(climate.temperature()),
                EnvironmentCalculator.humidityOf(climate.downfall()));
    }
}
