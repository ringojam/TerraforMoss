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

        // Environment sources (blocks). Fluids use the vanilla fluid tags #minecraft:water / #minecraft:lava.
        // Effects are defined in core.environment.EnvironmentCalculator; matching in environment.EnvironmentSources.
        /** Lit campfires (temperature +2 / humidity -1 steps). Only counted while the block state is lit. */
        public static final TagKey<Block> HEAT_SOURCES_LOW = BlockTags.create(Terraformoss.id("heat_sources/low"));
        /** Fire (+2 / -1 steps). */
        public static final TagKey<Block> HEAT_SOURCES_MEDIUM = BlockTags.create(Terraformoss.id("heat_sources/medium"));
        /** Ice (temperature -1 step). */
        public static final TagKey<Block> COLD_SOURCES_LOW = BlockTags.create(Terraformoss.id("cold_sources/low"));
        /** Packed ice (-2 steps). */
        public static final TagKey<Block> COLD_SOURCES_MEDIUM = BlockTags.create(Terraformoss.id("cold_sources/medium"));
        /** Blue ice (-3 steps). */
        public static final TagKey<Block> COLD_SOURCES_HIGH = BlockTags.create(Terraformoss.id("cold_sources/high"));

        /** Blocks the hammer breaks at {@code HammerItem.FAST_BREAKING_SPEED} (speed only, drops unchanged). */
        public static final TagKey<Block> HAMMER_FAST_BREAKING = BlockTags.create(Terraformoss.id("hammer_fast_breaking"));

        private Blocks() {
        }
    }

    public static final class Items {
        public static final TagKey<Item> MOSS_STONES = ItemTags.create(Terraformoss.id("moss_stones"));
        /** Knives for the cutting board (Phase 7). Other mods' knives can be added to this tag. */
        public static final TagKey<Item> KNIVES = ItemTags.create(Terraformoss.id("knives"));
        /** Tools that {@code ToolCraftingRecipe} damages instead of consuming (the hammer). */
        public static final TagKey<Item> CRAFTING_TOOLS = ItemTags.create(Terraformoss.id("crafting_tools"));

        private Items() {
        }
    }
}
