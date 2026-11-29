package terraformoss.datagen;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;
import terraformoss.Terraformoss;
import terraformoss.registry.ModBlocks;

/** Generates blockstates, block models and the matching block item models. */
final class ModBlockStateProvider extends BlockStateProvider {
    private static final ResourceLocation STONE = ResourceLocation.withDefaultNamespace("block/stone");
    private static final ResourceLocation DEEPSLATE = ResourceLocation.withDefaultNamespace("block/deepslate");
    private static final ResourceLocation NETHERRACK = ResourceLocation.withDefaultNamespace("block/netherrack");

    ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFiles) {
        super(output, Terraformoss.MOD_ID, existingFiles);
    }

    @Override
    protected void registerStatesAndModels() {
        for (DeferredBlock<Block> mossStone : ModBlocks.mossStones()) {
            simpleBlockWithItem(mossStone.get(), cubeAll(mossStone.get()));
        }

        // Ores = vanilla base texture + Terraformoss overlay (deepslate variants share the overlay).
        ore(ModBlocks.MOSS_ORE, STONE, "moss_ore_overlay");
        ore(ModBlocks.DEEPSLATE_MOSS_ORE, DEEPSLATE, "moss_ore_overlay");
        ore(ModBlocks.DENSE_MOSS_ORE, STONE, "dense_moss_ore_overlay");
        ore(ModBlocks.DEEPSLATE_DENSE_MOSS_ORE, DEEPSLATE, "dense_moss_ore_overlay");
        ore(ModBlocks.INDUSTRIAL_MOSS_ORE, STONE, "industrial_moss_ore_overlay");
        ore(ModBlocks.DEEPSLATE_INDUSTRIAL_MOSS_ORE, DEEPSLATE, "industrial_moss_ore_overlay");
        ore(ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE, NETHERRACK, "nether_industrial_moss_ore_overlay");
    }

    /** Two full-cube elements (base + cutout overlay), the same technique as the vanilla grass block. */
    private void ore(DeferredBlock<? extends Block> block, ResourceLocation base, String overlay) {
        BlockModelBuilder model = models().withExistingParent(block.getId().getPath(), mcLoc("block/block"))
                .renderType("cutout")
                .texture("particle", base)
                .texture("base", base)
                .texture("overlay", modLoc("block/" + overlay))
                .element().cube("#base").end()
                .element().cube("#overlay").end();
        simpleBlockWithItem(block.get(), model);
    }
}
