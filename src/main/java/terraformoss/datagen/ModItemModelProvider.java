package terraformoss.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import terraformoss.Terraformoss;
import terraformoss.registry.ModItems;

/** Generates models for plain (non-block) items. Block item models come from {@link ModBlockStateProvider}. */
final class ModItemModelProvider extends ItemModelProvider {
    ModItemModelProvider(PackOutput output, ExistingFileHelper existingFiles) {
        super(output, Terraformoss.MOD_ID, existingFiles);
    }

    @Override
    protected void registerModels() {
        ModItems.MOSS_BALLS.forEach(item -> basicItem(item.get()));
        ModItems.MATERIALS.forEach(item -> basicItem(item.get()));
        handheldItem(ModItems.HAMMER.get());
        handheldItem(ModItems.KNIFE.get());
    }
}
