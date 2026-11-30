package terraformoss.api.energy;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;

/**
 * Something that consumes MoE, in μMoE ({@link terraformoss.core.energy.MoeUnits}).
 *
 * <p>Power sources (bare-handed work, jumping, the hand crank now; water wheel and thermoelectric generator
 * later) only call {@link #acceptMoe(long)}; the receiver does not care where the energy came from. Up to Tier 3,
 * sources are attached directly to the machine ({@link #attachedTo}); there is no MoE storage or transport, and
 * in Tier 1 the accepted MoE is only held as processing progress. Not exposed as a NeoForge capability (yet).
 */
public interface MoeReceiver {
    /**
     * Offers energy to this receiver. Server side only.
     *
     * @param microMoe energy offered in μMoE; non-positive values are rejected
     * @return the amount actually accepted (0..microMoe). Energy that is not accepted is NOT lost — it simply
     *         stays with the caller (e.g. when nothing can be processed, or the remainder exceeds what the current
     *         recipe still needs).
     */
    long acceptMoe(long microMoe);

    /**
     * The receiver directly attached to a power source: the block entity on the {@code side} of {@code sourcePos}.
     * Shared by all direct-attachment sources (hand crank, later water wheel / thermoelectric generator). Only
     * looks at that one neighbour; never forces chunk loading.
     */
    static Optional<MoeReceiver> attachedTo(BlockGetter level, BlockPos sourcePos, Direction side) {
        return level.getBlockEntity(sourcePos.relative(side)) instanceof MoeReceiver receiver
                ? Optional.of(receiver) : Optional.empty();
    }
}
