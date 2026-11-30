package terraformoss.content.block;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import terraformoss.TranslationKeys;
import terraformoss.api.energy.MoeReceiver;

/**
 * ハンドクランク (hand crank): Tier 1 player-powered source attached directly to one machine.
 *
 * <p>{@link #FACING} points from the crank to the machine it drives. The crank can only exist next to a
 * {@link MoeReceiver} on that side (it pops off as an item when the machine is removed), so cranks can never be
 * chained. No block entity, no MoE buffer, no inventory, no GUI, no ticking: each right-click
 * ({@link #turn}) offers {@link #MOE_PER_TURN} to the machine and costs food exhaustion only if the machine
 * accepted MoE.
 */
public class HandCrankBlock extends DirectionalBlock {
    public static final MapCodec<HandCrankBlock> CODEC = simpleCodec(HandCrankBlock::new);
    /**
     * Handle position, 0..3 = 0°/90°/180°/270° around the axle. Advanced by one step on every turn that powered
     * the machine — a visual-only "animation" kept in the block state (no block entity, no ticking, synced and
     * saved by vanilla).
     */
    public static final IntegerProperty ANGLE = IntegerProperty.create("angle", 0, 3);

    // ---- Tunable values (provisional) ---------------------------------------------------------------
    /** μMoE offered per turn. */
    public static final long MOE_PER_TURN = 128;
    /** Food exhaustion per turn that was accepted by the machine (vanilla FoodData; 4.0 = 1 saturation/food point). */
    public static final float EXHAUSTION_PER_TURN = 0.4F;
    /** Minimum food level (0..20) needed to turn the crank. */
    public static final int MIN_FOOD_LEVEL = 6;
    /** Minimum game ticks between two turns by the same player. */
    public static final long COOLDOWN_TICKS = 5;

    /** Last turn (game time) per player. Server-side, in memory only; stale entries are harmless. */
    private static final Map<UUID, Long> LAST_TURN = new HashMap<>();

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            // Mounting plate (4 px) against the machine, axle + arm + handle in the rest of the block.
            SHAPES.put(facing, Shapes.or(slab(facing, 0, 4, 2, 14), slab(facing, 4, 15, 1, 15))); // any handle angle
        }
    }

    public HandCrankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ANGLE, 0));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ANGLE);
    }

    // ---- Attachment ---------------------------------------------------------------------------------

    /** Prefers the face the player clicked on, then the directions the player looks at. Null = no machine nearby. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState clicked = defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
        if (clicked.canSurvive(context.getLevel(), context.getClickedPos())) {
            return clicked;
        }
        for (Direction direction : context.getNearestLookingDirections()) {
            BlockState state = defaultBlockState().setValue(FACING, direction);
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                return state;
            }
        }
        return null;
    }

    /** Only directly attached to a machine that accepts MoE (a crank is not one: no chaining). */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return MoeReceiver.attachedTo(level, pos, state.getValue(FACING)).isPresent();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == state.getValue(FACING) && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    // ---- Turning ------------------------------------------------------------------------------------

    /** Vanilla calls this for the main hand only, so one click never turns twice. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hitResult) {
        if (!level.isClientSide) {
            turn(level, pos, state, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * One turn by {@code player}, server side: checks the attached machine, the player's food level and the
     * cooldown, offers {@link #MOE_PER_TURN} and charges exhaustion only for accepted MoE.
     *
     * @return μMoE accepted by the machine (0 = nothing happened, no food was used)
     */
    public static long turn(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide || player.isSpectator()) {
            return 0;
        }
        Optional<MoeReceiver> machine = MoeReceiver.attachedTo(level, pos, state.getValue(FACING));
        if (machine.isEmpty()) {
            return 0;
        }
        // Creative (or otherwise invulnerable) players: no hunger check and no exhaustion.
        boolean usesFood = !player.isCreative() && !player.getAbilities().invulnerable;
        if (usesFood && player.getFoodData().getFoodLevel() < MIN_FOOD_LEVEL) {
            player.displayClientMessage(Component.translatable(TranslationKeys.HAND_CRANK_TOO_HUNGRY, MIN_FOOD_LEVEL), true);
            return 0;
        }
        long now = level.getGameTime();
        Long last = LAST_TURN.get(player.getUUID());
        if (last != null && now >= last && now - last < COOLDOWN_TICKS) {
            return 0;
        }
        LAST_TURN.put(player.getUUID(), now);

        long accepted = machine.get().acceptMoe(MOE_PER_TURN);
        if (accepted > 0) {
            if (usesFood) {
                player.causeFoodExhaustion(EXHAUSTION_PER_TURN);
            }
            // Turn the handle a quarter (client update only; neighbours are not affected).
            BlockState current = level.getBlockState(pos);
            if (current.hasProperty(ANGLE)) {
                level.setBlock(pos, current.cycle(ANGLE), Block.UPDATE_CLIENTS);
            }
            level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 0.7F);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        3, 0.15, 0.15, 0.15, 0.01);
            }
        }
        return accepted;
    }

    // ---- Shapes -------------------------------------------------------------------------------------

    /**
     * Box from {@code depthFrom} to {@code depthTo} pixels away from the machine side ({@code facing}), spanning
     * {@code crossFrom..crossTo} pixels on the two other axes.
     */
    private static VoxelShape slab(Direction facing, double depthFrom, double depthTo, double crossFrom, double crossTo) {
        double near = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 16 - depthTo : depthFrom;
        double far = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 16 - depthFrom : depthTo;
        return switch (facing.getAxis()) {
            case X -> Block.box(near, crossFrom, crossFrom, far, crossTo, crossTo);
            case Y -> Block.box(crossFrom, near, crossFrom, crossTo, far, crossTo);
            case Z -> Block.box(crossFrom, crossFrom, near, crossTo, crossTo, far);
        };
    }
}
