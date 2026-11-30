package terraformoss.content.block;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import terraformoss.content.blockentity.ItemHolderBlockEntity;
import terraformoss.core.environment.TemperatureLevel;
import terraformoss.environment.EnvironmentalTransformation;
import terraformoss.environment.EnvironmentalTransformation.Result;
import terraformoss.recipe.DryingRecipe;
import terraformoss.recipe.StationRecipes;
import terraformoss.registry.ModBlockEntities;

/**
 * 乾燥棚 (drying rack, Phase 7): holds one item and dries it on random ticks when the environment meets its
 * {@code terraformoss:drying} recipe. No GUI, no MoE, no ticker, no progress.
 *
 * <p>{@link #DRYING} ("waiting to be dried") is true only while the held item has exactly one drying recipe; only
 * then does the block random-tick ({@link #isRandomlyTicking}), so empty racks and finished items cost nothing.
 * After drying the flag is cleared: a result is never dried again until it is taken off and put back.
 * Right-click with an item on an empty rack: put 1 item; empty hand: take the item; an item on a full rack: refused.
 */
public class DryingRackBlock extends BaseEntityBlock {
    public static final MapCodec<DryingRackBlock> CODEC = simpleCodec(DryingRackBlock::new);
    public static final BooleanProperty DRYING = BooleanProperty.create("drying");
    /**
     * Volume of the "baked" sound when a recipe with min_temperature >= normal finishes (user request: the sound of
     * an item burning up, {@code entity.generic.burn}; vanilla plays it at 0.4).
     */
    public static final float BAKED_SOUND_VOLUME = 0.4F;

    /** Two side posts, the shelf (y 8-9) and the top bar; matches the block model. */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1, 0, 6, 3, 16, 10),
            Block.box(13, 0, 6, 15, 16, 10),
            Block.box(3, 8, 2, 13, 9, 14),
            Block.box(3, 14, 7, 13, 16, 9));

    public DryingRackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DRYING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DRYING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemHolderBlockEntity(ModBlockEntities.DRYING_RACK.get(), pos, state);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(DRYING);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ItemHolderBlockEntity rack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // empty hand → useWithoutItem (take)
        }
        if (!rack.isEmpty()) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // full: refused (the item is used normally)
        }
        if (!level.isClientSide) {
            ItemHolderInteraction.put(level, rack, stack, player);
            updateDrying(level, pos, state, rack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ItemHolderBlockEntity rack) || rack.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemHolderInteraction.take(level, rack, player);
            updateDrying(level, pos, state, rack);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        dry(level, pos, state, random.nextFloat());
    }

    /**
     * One drying attempt with the uniform roll {@code roll}. Nothing is computed for empty or finished racks; the
     * chance, environment sampling (never loads chunks), completeness and condition are checked by
     * {@link EnvironmentalTransformation#evaluate}. On success the item becomes the result and DRYING is cleared.
     */
    public static Result dry(ServerLevel level, BlockPos pos, BlockState state, float roll) {
        if (!state.getValue(DRYING) || !(level.getBlockEntity(pos) instanceof ItemHolderBlockEntity rack)
                || rack.isEmpty()) {
            return Result.NO_RECIPE;
        }
        Optional<RecipeHolder<DryingRecipe>> recipe = StationRecipes.drying(level.getRecipeManager(), rack.getItem());
        if (recipe.isEmpty()) { // recipes changed (reload) or became ambiguous: stop ticking
            level.setBlock(pos, state.setValue(DRYING, false), Block.UPDATE_ALL);
            return Result.NO_RECIPE;
        }
        DryingRecipe drying = recipe.get().value();
        Result result = EnvironmentalTransformation.evaluate(level, pos, drying.environment(), drying.chance(), roll);
        if (result == Result.TRANSFORMED) {
            rack.setItem(drying.result().copy());
            level.setBlock(pos, state.setValue(DRYING, false), Block.UPDATE_ALL);
            if (playsBakedSound(drying)) {
                // same pitch as an item burning up in lava / fire (2.0-2.4)
                level.playSound(null, pos, SoundEvents.GENERIC_BURN, SoundSource.BLOCKS, BAKED_SOUND_VOLUME,
                        2.0F + level.getRandom().nextFloat() * 0.4F);
            }
        }
        return result;
    }

    /** A quiet baking sound for recipes that need normal temperature or warmer (min_temperature >= normal). */
    public static boolean playsBakedSound(DryingRecipe recipe) {
        return recipe.environment().minTemperature()
                .map(level -> level.value() >= TemperatureLevel.NORMAL.value())
                .orElse(false);
    }

    /** DRYING = the held item has exactly one drying recipe. */
    private static void updateDrying(Level level, BlockPos pos, BlockState state, ItemHolderBlockEntity rack) {
        boolean drying = StationRecipes.drying(level.getRecipeManager(), rack.getItem()).isPresent();
        if (state.getValue(DRYING) != drying) {
            level.setBlock(pos, state.setValue(DRYING, drying), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ItemHolderBlockEntity rack) {
            rack.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
