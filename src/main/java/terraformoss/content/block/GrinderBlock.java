package terraformoss.content.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import terraformoss.content.blockentity.ProcessingBlockEntity;
import terraformoss.menu.ProcessingMenu;
import terraformoss.recipe.ProcessingKind;

/**
 * Tier 1 苔粉砕機 (moss grinder): powered by players jumping on top of it, not by the GUI button.
 * Jump power is specific to this Tier 1 block — it is not part of the shared processing code.
 *
 * <p>Detection uses {@link #fallOn}, which vanilla calls once per landing (fall distance is reset afterwards)
 * and, for players, on the server from their movement. Standing still never calls it. A normal jump in place
 * falls ~1.25 blocks; jumping onto the grinder from the ground ~0.25; half-block steps 0.5.
 */
public class GrinderBlock extends ProcessingBlock {
    /** Minimum fall distance of a landing that counts (provisional; tune in game). */
    public static final float MIN_FALL_DISTANCE = 1.0F;
    /** μMoE per valid landing, independent of the height fallen from (provisional). */
    public static final long MOE_PER_JUMP = 4;

    private final MapCodec<GrinderBlock> codec;

    public GrinderBlock(Properties properties, ProcessingKind kind,
                        Supplier<BlockEntityType<ProcessingBlockEntity>> blockEntityType,
                        Supplier<MenuType<ProcessingMenu>> menuType, Supplier<SoundEvent> completionSound) {
        super(properties, kind, blockEntityType, menuType, completionSound);
        this.codec = simpleCodec(props -> new GrinderBlock(props, kind, blockEntityType, menuType, completionSound));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    /** No GUI work button: the grinder is powered by jumping only. */
    @Override
    public boolean hasWorkButton() {
        return false;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        super.fallOn(level, state, pos, entity, fallDistance); // keep normal fall damage
        if (level.isClientSide || fallDistance < MIN_FALL_DISTANCE
                || !(entity instanceof Player player) || player.isSpectator()) {
            return; // mobs, item entities, small drops and the client never supply MoE
        }
        if (level.getBlockEntity(pos) instanceof ProcessingBlockEntity machine
                && machine.acceptMoe(MOE_PER_JUMP) > 0
                && level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 1.1F);
            serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 10, 0.25, 0.02, 0.25, 0.05);
        }
    }
}
