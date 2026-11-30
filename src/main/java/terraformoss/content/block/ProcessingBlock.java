package terraformoss.content.block;

import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import terraformoss.content.blockentity.ProcessingBlockEntity;
import terraformoss.menu.ProcessingMenu;
import terraformoss.recipe.ProcessingKind;

/**
 * Block of a single-input / single-output processing machine. One class for all such machines; the
 * per-machine differences are constructor arguments (kind, block entity type, menu type, sound).
 *
 * <p>Right-click opens the GUI (like a chest; sneaking with an item in hand still places/uses the item, vanilla
 * behaviour). Bare-handed work is supplied with the GUI work button ({@code ProcessingMenu#clickMenuButton}).
 * Vanilla calls {@code useWithoutItem} only for the main hand, so one click never acts twice.
 * No ticker: {@code getTicker} is not overridden (BaseEntityBlock returns null).
 */
public class ProcessingBlock extends BaseEntityBlock {
    private final ProcessingKind kind;
    private final Supplier<BlockEntityType<ProcessingBlockEntity>> blockEntityType;
    private final Supplier<MenuType<ProcessingMenu>> menuType;
    private final Supplier<SoundEvent> completionSound;
    private final MapCodec<ProcessingBlock> codec;

    public ProcessingBlock(Properties properties, ProcessingKind kind,
                           Supplier<BlockEntityType<ProcessingBlockEntity>> blockEntityType,
                           Supplier<MenuType<ProcessingMenu>> menuType, Supplier<SoundEvent> completionSound) {
        super(properties);
        this.kind = kind;
        this.blockEntityType = blockEntityType;
        this.menuType = menuType;
        this.completionSound = completionSound;
        this.codec = simpleCodec(props -> new ProcessingBlock(props, kind, blockEntityType, menuType, completionSound));
    }

    public ProcessingKind kind() {
        return kind;
    }

    public MenuType<ProcessingMenu> menuType() {
        return menuType.get();
    }

    public SoundEvent completionSound() {
        return completionSound.get();
    }

    /** Whether the GUI work button (bare-handed work) powers this machine. */
    public boolean hasWorkButton() {
        return true;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return blockEntityType.get().create(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof ProcessingBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.openMenu(machine, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Drops the stored items exactly once, when the block is really replaced (not on state changes). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ProcessingBlockEntity machine) {
            machine.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** BaseEntityBlock defaults to INVISIBLE; machines use a normal block model. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
