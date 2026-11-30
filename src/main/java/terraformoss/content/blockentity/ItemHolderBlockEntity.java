package terraformoss.content.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Holds one item stack for a primitive station (Phase 7: drying rack, cutting board; one BlockEntityType each).
 * A placed input is always 1 item; a result may be a larger stack (cutting: moss fiber ×2) and is taken back whole.
 *
 * <p>No ticker, no capability (no hoppers / automation yet), no GUI. Saved with the chunk; synced to clients only
 * when the item changes ({@link #getUpdatePacket}) and with the chunk's initial data ({@link #getUpdateTag}), so
 * the renderer can draw it. Nothing else is stored (no progress, no time).
 */
public class ItemHolderBlockEntity extends BlockEntity {
    private static final String TAG_ITEM = "item";

    private ItemStack item = ItemStack.EMPTY;

    public ItemHolderBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The held stack (do not modify it; use {@link #setItem} / {@link #removeItem}). */
    public ItemStack getItem() {
        return item;
    }

    public boolean isEmpty() {
        return item.isEmpty();
    }

    public void setItem(ItemStack stack) {
        item = stack;
        changed();
    }

    /** Takes the whole held stack out (empty when nothing is held). */
    public ItemStack removeItem() {
        ItemStack taken = item;
        item = ItemStack.EMPTY;
        changed();
        return taken;
    }

    /** Drops the held stack into the world and forgets it (block removed). The block itself drops by loot table. */
    public void dropContents() {
        if (level != null && !item.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), item);
            item = ItemStack.EMPTY;
            setChanged();
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!item.isEmpty()) {
            tag.put(TAG_ITEM, item.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        // Absent or an empty compound (client update after the item was taken) both mean "empty".
        item = tag.contains(TAG_ITEM) ? ItemStack.parseOptional(registries, tag.getCompound(TAG_ITEM)) : ItemStack.EMPTY;
    }

    /**
     * Data sent to clients (initial chunk data and change packets): always contains the item key, written as an
     * empty compound when nothing is held. NeoForge's default {@code onDataPacket} ignores a completely empty tag,
     * so without the key a client would never see the item being taken off (bug found in manual testing).
     */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put(TAG_ITEM, item.saveOptional(registries));
        return tag;
    }

    /** Sent on {@code sendBlockUpdated}, i.e. only when the item changed. */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
