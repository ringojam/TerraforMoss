package terraformoss.content.block;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import terraformoss.content.blockentity.ItemHolderBlockEntity;

/** Putting one item on / taking the item off a primitive station (shared by the drying rack and the cutting board). */
final class ItemHolderInteraction {
    private ItemHolderInteraction() {
    }

    /** Puts 1 item of {@code stack} on the empty {@code holder} (consumed unless the player has infinite materials). */
    static void put(Level level, ItemHolderBlockEntity holder, ItemStack stack, Player player) {
        holder.setItem(stack.copyWithCount(1));
        stack.consume(1, player);
        level.playSound(null, holder.getBlockPos(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** Gives the whole held stack to the player (dropped at the player when the inventory is full). */
    static void take(Level level, ItemHolderBlockEntity holder, Player player) {
        ItemStack taken = holder.removeItem();
        if (!player.getInventory().add(taken)) {
            player.drop(taken, false);
        }
        level.playSound(null, holder.getBlockPos(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
