package terraformoss.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import terraformoss.Terraformoss;
import terraformoss.content.blockentity.ItemHolderBlockEntity;
import terraformoss.content.blockentity.ProcessingBlockEntity;

/**
 * One BlockEntityType per machine, all creating the shared {@link ProcessingBlockEntity}; one per primitive station
 * (Phase 7), creating the shared {@link ItemHolderBlockEntity}.
 */
@SuppressWarnings("DataFlowIssue") // the data fixer type is null for mod block entities
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Terraformoss.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProcessingBlockEntity>> MOSS_PRESS =
            BLOCK_ENTITY_TYPES.register("moss_press", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ProcessingBlockEntity(ModBlockEntities.MOSS_PRESS.get(), pos, state),
                    ModBlocks.MOSS_PRESS.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProcessingBlockEntity>> MOSS_GRINDER =
            BLOCK_ENTITY_TYPES.register("moss_grinder", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ProcessingBlockEntity(ModBlockEntities.MOSS_GRINDER.get(), pos, state),
                    ModBlocks.MOSS_GRINDER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProcessingBlockEntity>> MOSS_FORMING_TABLE =
            BLOCK_ENTITY_TYPES.register("moss_forming_table", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ProcessingBlockEntity(ModBlockEntities.MOSS_FORMING_TABLE.get(), pos, state),
                    ModBlocks.MOSS_FORMING_TABLE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ItemHolderBlockEntity>> DRYING_RACK =
            BLOCK_ENTITY_TYPES.register("drying_rack", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ItemHolderBlockEntity(ModBlockEntities.DRYING_RACK.get(), pos, state),
                    ModBlocks.DRYING_RACK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ItemHolderBlockEntity>> CUTTING_BOARD =
            BLOCK_ENTITY_TYPES.register("cutting_board", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new ItemHolderBlockEntity(ModBlockEntities.CUTTING_BOARD.get(), pos, state),
                    ModBlocks.CUTTING_BOARD.get()).build(null));

    private ModBlockEntities() {
    }
}
