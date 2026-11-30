package terraformoss.content.block;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import terraformoss.content.blockentity.ItemHolderBlockEntity;
import terraformoss.recipe.CuttingRecipe;
import terraformoss.recipe.StationRecipes;
import terraformoss.registry.ModBlockEntities;

/**
 * 切断台 (cutting board, Phase 7): a thin wooden board facing the placer. Holds one item; right-clicking it with
 * a matching tool ({@code terraformoss:cutting} recipe) cuts it at once: the result stack stays on the board, the
 * tool takes {@code tool_damage} (vanilla {@code hurtAndBreak}: unbreaking, breaking, creative). No GUI, no MoE,
 * no ticker. A wrong tool or item does nothing and costs no durability.
 */
public class CuttingBoardBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<CuttingBoardBlock> CODEC = simpleCodec(CuttingBoardBlock::new);

    /** 14 × 2 × 12 board, the long side across the facing direction (north/south vs east/west). */
    private static final VoxelShape SHAPE_NORTH_SOUTH = Block.box(1, 0, 2, 15, 2, 14);
    private static final VoxelShape SHAPE_EAST_WEST = Block.box(2, 0, 1, 14, 2, 15);

    public CuttingBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_NORTH_SOUTH : SHAPE_EAST_WEST;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemHolderBlockEntity(ModBlockEntities.CUTTING_BOARD.get(), pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ItemHolderBlockEntity board)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // empty hand → useWithoutItem (take)
        }
        if (board.isEmpty()) {
            if (!level.isClientSide) {
                ItemHolderInteraction.put(level, board, stack, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // Only a single placed item is cut (a result stack must be taken first).
        Optional<RecipeHolder<CuttingRecipe>> recipe = board.getItem().getCount() == 1
                ? StationRecipes.cutting(level.getRecipeManager(), board.getItem(), stack) : Optional.empty();
        if (recipe.isEmpty()) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // wrong tool / item: nothing, no damage
        }
        if (!level.isClientSide) {
            cut((ServerLevel) level, pos, board, recipe.get().value(), stack, player, hand);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void cut(ServerLevel level, BlockPos pos, ItemHolderBlockEntity board, CuttingRecipe recipe,
                            ItemStack tool, Player player, InteractionHand hand) {
        ItemStack input = board.getItem().copy();
        board.setItem(recipe.result().copy());
        if (recipe.toolDamage() > 0) {
            tool.hurtAndBreak(recipe.toolDamage(), player, LivingEntity.getSlotForHand(hand));
        }
        level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, input), pos.getX() + 0.5, pos.getY() + 0.2,
                pos.getZ() + 0.5, 8, 0.15, 0.05, 0.15, 0.05);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ItemHolderBlockEntity board) || board.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemHolderInteraction.take(level, board, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ItemHolderBlockEntity board) {
            board.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
