package terraformoss.datagen;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import terraformoss.Terraformoss;
import terraformoss.registry.ModItems;
import terraformoss.registry.ModTags;

final class ModItemTagsProvider extends ItemTagsProvider {
    ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                        CompletableFuture<TagLookup<Block>> blockTags, ExistingFileHelper existingFiles) {
        super(output, lookup, blockTags, Terraformoss.MOD_ID, existingFiles);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        copy(ModTags.Blocks.MOSS_STONES, ModTags.Items.MOSS_STONES);
        copy(Tags.Blocks.ORES, Tags.Items.ORES);
        copy(Tags.Blocks.ORES_IN_GROUND_STONE, Tags.Items.ORES_IN_GROUND_STONE);
        copy(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE, Tags.Items.ORES_IN_GROUND_DEEPSLATE);
        copy(Tags.Blocks.ORES_IN_GROUND_NETHERRACK, Tags.Items.ORES_IN_GROUND_NETHERRACK);

        // Phase 6. The hammer is damaged (not consumed) by ToolCraftingRecipe.
        tag(ModTags.Items.CRAFTING_TOOLS).add(ModItems.HAMMER.get());
        // Phase 7: knives for the cutting board (other mods' knives can be added here or by datapack)
        tag(ModTags.Items.KNIVES).add(ModItems.KNIFE.get());
        // Provisional: treated as a pickaxe (enchantable like one: efficiency, silk touch, fortune, unbreaking...).
        tag(ItemTags.PICKAXES).add(ModItems.HAMMER.get());
        tag(Tags.Items.MINING_TOOL_TOOLS).add(ModItems.HAMMER.get());

        // Phase B1 building materials (block items of the shape tags)
        copy(BlockTags.STAIRS, ItemTags.STAIRS);
        copy(BlockTags.SLABS, ItemTags.SLABS);
        copy(BlockTags.WALLS, ItemTags.WALLS);
    }
}
