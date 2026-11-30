package terraformoss.datagen;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import terraformoss.Terraformoss;
import terraformoss.content.building.BuildingMaterialSet.Category;
import terraformoss.registry.BuildingBlocks;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModTags;

final class ModBlockTagsProvider extends BlockTagsProvider {
    ModBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                         ExistingFileHelper existingFiles) {
        super(output, lookup, Terraformoss.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // 苔石 of every fold. 1重 = vanilla moss block.
        tag(ModTags.Blocks.MOSS_STONES).add(Blocks.MOSS_BLOCK);
        ModBlocks.mossStones().forEach(block -> {
            tag(ModTags.Blocks.MOSS_STONES).add(block.get());
            // Provisional: hoe is the fast tool (like vanilla moss); drops with any tool or by hand.
            tag(BlockTags.MINEABLE_WITH_HOE).add(block.get());
        });

        // Ores: pickaxe. Moss ore = any pickaxe (wood+), dense = stone+, industrial = iron+ (provisional).
        ModBlocks.ORES.forEach(ore -> {
            tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ore.get());
            tag(Tags.Blocks.ORES).add(ore.get());
        });
        tag(BlockTags.NEEDS_STONE_TOOL).add(ModBlocks.DENSE_MOSS_ORE.get(), ModBlocks.DEEPSLATE_DENSE_MOSS_ORE.get());
        tag(BlockTags.NEEDS_IRON_TOOL).add(ModBlocks.INDUSTRIAL_MOSS_ORE.get(),
                ModBlocks.DEEPSLATE_INDUSTRIAL_MOSS_ORE.get(), ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE.get());

        tag(Tags.Blocks.ORES_IN_GROUND_STONE).add(ModBlocks.MOSS_ORE.get(), ModBlocks.DENSE_MOSS_ORE.get(),
                ModBlocks.INDUSTRIAL_MOSS_ORE.get());
        tag(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE).add(ModBlocks.DEEPSLATE_MOSS_ORE.get(),
                ModBlocks.DEEPSLATE_DENSE_MOSS_ORE.get(), ModBlocks.DEEPSLATE_INDUSTRIAL_MOSS_ORE.get());
        tag(Tags.Blocks.ORES_IN_GROUND_NETHERRACK).add(ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE.get());

        // Machines: fast tool by material, but they drop by hand too (no requiresCorrectToolForDrops).
        tag(BlockTags.MINEABLE_WITH_AXE).add(ModBlocks.MOSS_PRESS.get(), ModBlocks.MOSS_FORMING_TABLE.get(),
                ModBlocks.HAND_CRANK.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModBlocks.MOSS_GRINDER.get());

        // Environment sources (other mods can add their blocks to these tags)
        tag(ModTags.Blocks.HEAT_SOURCES_LOW).addTag(BlockTags.CAMPFIRES);
        tag(ModTags.Blocks.HEAT_SOURCES_MEDIUM).addTag(BlockTags.FIRE);
        tag(ModTags.Blocks.COLD_SOURCES_LOW).add(Blocks.ICE);
        tag(ModTags.Blocks.COLD_SOURCES_MEDIUM).add(Blocks.PACKED_ICE);
        tag(ModTags.Blocks.COLD_SOURCES_HIGH).add(Blocks.BLUE_ICE);

        // Phase 7: wooden stations, axe (drop by hand too)
        ModBlocks.STATIONS.forEach(station -> tag(BlockTags.MINEABLE_WITH_AXE).add(station.get()));
        // Phase 6: environment blocks are dug with a shovel (they drop by hand too).
        ModBlocks.ENVIRONMENT_BLOCKS.forEach(block -> tag(BlockTags.MINEABLE_WITH_SHOVEL).add(block.get()));
        // Hammer: fast breaking only (drops still follow the stone tier). Crying obsidian is deliberately absent.
        tag(ModTags.Blocks.HAMMER_FAST_BREAKING).add(Blocks.OBSIDIAN);

        // Vanilla: breaking a block in this tag angers nearby piglins. No custom AI / tick logic.
        tag(BlockTags.GUARDED_BY_PIGLINS).add(ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE.get());

        // Phase B1 building materials: cork = axe, the rest = pickaxe (any tier). Vanilla shape tags, so walls
        // connect to other walls and stairs / slabs / walls behave like the vanilla ones (mob pathing etc.).
        BuildingBlocks.entries().forEach(entry -> entry.blocks().forEach((shape, holder) -> {
            Block block = holder.get();
            tag(entry.set().category() == Category.CORK ? BlockTags.MINEABLE_WITH_AXE : BlockTags.MINEABLE_WITH_PICKAXE)
                    .add(block);
            switch (shape) {
                case STAIRS -> tag(BlockTags.STAIRS).add(block);
                case SLAB -> tag(BlockTags.SLABS).add(block);
                case WALL -> tag(BlockTags.WALLS).add(block);
                case BASE, SHEET -> {
                }
            }
        }));
    }
}
