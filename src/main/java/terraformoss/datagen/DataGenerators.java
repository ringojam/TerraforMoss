package terraformoss.datagen;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import terraformoss.Terraformoss;

/** Entry point of {@code runData}. Output: src/generated/resources. */
// GatherDataEvent is a mod-bus event; NeoForge picks the bus from the event type (the `bus` attribute is deprecated).
@EventBusSubscriber(modid = Terraformoss.MOD_ID)
public final class DataGenerators {
    private DataGenerators() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        ExistingFileHelper existingFiles = event.getExistingFileHelper();
        CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

        // Client assets
        generator.addProvider(event.includeClient(), new ModBlockStateProvider(output, existingFiles));
        generator.addProvider(event.includeClient(), new ModItemModelProvider(output, existingFiles));
        generator.addProvider(event.includeClient(), new ModLanguageProviders.EnUs(output));
        generator.addProvider(event.includeClient(), new ModLanguageProviders.JaJp(output));

        // Server data
        // Worldgen (configured/placed features, biome modifiers) → data/terraformoss/worldgen, neoforge/biome_modifier
        generator.addProvider(event.includeServer(), new DatapackBuiltinEntriesProvider(output, lookup,
                ModOreGeneration.registrySetBuilder(), Set.of(Terraformoss.MOD_ID)));
        generator.addProvider(event.includeServer(), new ModRecipeProvider(output, lookup));
        ModBlockTagsProvider blockTags = generator.addProvider(event.includeServer(),
                new ModBlockTagsProvider(output, lookup, existingFiles));
        generator.addProvider(event.includeServer(),
                new ModItemTagsProvider(output, lookup, blockTags.contentsGetter(), existingFiles));
        generator.addProvider(event.includeServer(), new ModLootModifierProvider(output, lookup));
        generator.addProvider(event.includeServer(), new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(ModBlockLootProvider::new, LootContextParamSets.BLOCK)),
                lookup));
    }
}
