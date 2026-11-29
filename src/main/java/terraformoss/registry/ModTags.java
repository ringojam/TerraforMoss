package terraformoss.registry;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import terraformoss.Terraformoss;

public final class ModTags {
    private ModTags() {
    }

    public static final class Blocks {
        /** 苔石 of every fold (1重 = vanilla moss block, 2重, ...). */
        public static final TagKey<Block> MOSS_STONES = BlockTags.create(Terraformoss.id("moss_stones"));

        private Blocks() {
        }
    }

    public static final class Items {
        public static final TagKey<Item> MOSS_STONES = ItemTags.create(Terraformoss.id("moss_stones"));

        private Items() {
        }
    }
}
