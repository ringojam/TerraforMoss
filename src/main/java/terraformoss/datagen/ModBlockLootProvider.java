package terraformoss.datagen;

import java.util.Set;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import terraformoss.content.building.BuildingMaterialSet.Shape;
import terraformoss.content.item.HammerItem;
import terraformoss.registry.BuildingBlocks;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;

/**
 * Block drops. {@link #getKnownBlocks()} makes datagen fail if a registered block has no loot table.
 *
 * <p>Future pickaxes (苔に覆われたツルハシ, Tier 4 pickaxe) are meant to be added here as extra loot-table
 * alternatives with a {@code match_tool} condition, keeping drops data-driven.
 */
final class ModBlockLootProvider extends BlockLootSubProvider {
    ModBlockLootProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        ModBlocks.mossStones().forEach(block -> dropSelf(block.get()));

        // 苔鉱石: silk touch → ore; otherwise 2-4 moss balls, fortune applies (ore formula).
        add(ModBlocks.MOSS_ORE.get(), mossOreDrops(ModBlocks.MOSS_ORE.get()));
        add(ModBlocks.DEEPSLATE_MOSS_ORE.get(), mossOreDrops(ModBlocks.DEEPSLATE_MOSS_ORE.get()));

        // 高密度苔鉱石: silk touch → ore; otherwise 1-2 dense moss balls, fortune has no effect.
        add(ModBlocks.DENSE_MOSS_ORE.get(), denseMossOreDrops(ModBlocks.DENSE_MOSS_ORE.get()));
        add(ModBlocks.DEEPSLATE_DENSE_MOSS_ORE.get(), denseMossOreDrops(ModBlocks.DEEPSLATE_DENSE_MOSS_ORE.get()));

        // 工業用苔鉱石 / ネザー工業用苔鉱石: always the ore block itself (fortune/silk touch irrelevant).
        dropSelf(ModBlocks.INDUSTRIAL_MOSS_ORE.get());
        dropSelf(ModBlocks.DEEPSLATE_INDUSTRIAL_MOSS_ORE.get());
        dropSelf(ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE.get());

        // Machines drop themselves; their contents are dropped by the block (ProcessingBlock#onRemove).
        ModBlocks.MACHINES.forEach(machine -> dropSelf(machine.get()));
        dropSelf(ModBlocks.HAND_CRANK.get());

        // Phase 6. Leaf mold: silk touch → the block, otherwise 1 leaf mold dust (exclusive; no fortune).
        ModBlocks.STATIONS.forEach(station -> dropSelf(station.get())); // held item: dropped by the block
        dropSelf(ModBlocks.MOSSY_CLAY.get());
        dropSelf(ModBlocks.ALTERED_MOSSY_CLAY.get());
        dropSelf(ModBlocks.MOSS_ATTACHED_DIRT.get());
        add(ModBlocks.LEAF_MOLD.get(),
                createSingleItemTableWithSilkTouch(ModBlocks.LEAF_MOLD.get(), ModItems.LEAF_MOLD_DUST.get()));

        // Phase B1 building materials: every shape drops itself; a double slab drops 2 (vanilla slab table).
        BuildingBlocks.entries().forEach(entry -> entry.blocks().forEach((shape, block) -> {
            if (shape == Shape.SLAB) {
                add(block.get(), createSlabItemTable(block.get()));
            } else {
                dropSelf(block.get());
            }
        }));
    }

    /**
     * Silk touch → the ore; the moss hammer → {@link HammerItem#MOSS_ORE_MIN_DROPS}-{@link HammerItem#MOSS_ORE_MAX_DROPS}
     * moss balls (Phase 6); any other tool → 2-4. Fortune (ore formula) applies to both counts.
     */
    private LootTable.Builder mossOreDrops(Block ore) {
        LootPoolEntryContainer.Builder<?> hammer = mossBalls(ore, HammerItem.MOSS_ORE_MIN_DROPS,
                HammerItem.MOSS_ORE_MAX_DROPS)
                .when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(ModItems.HAMMER.get())));
        return createSilkTouchDispatchTable(ore, hammer.otherwise(mossBalls(ore, 2, 4)));
    }

    private LootPoolSingletonContainer.Builder<?> mossBalls(Block ore, int min, int max) {
        HolderLookup.RegistryLookup<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        return applyExplosionDecay(ore, LootItem.lootTableItem(ModItems.MOSS_BALL.get())
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)))
                .apply(ApplyBonusCount.addOreBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE))));
    }

    private LootTable.Builder denseMossOreDrops(Block ore) {
        Item drop = ModItems.DENSE_MOSS_BALL.get();
        return createSilkTouchDispatchTable(ore, (LootPoolEntryContainer.Builder<?>) applyExplosionDecay(ore,
                LootItem.lootTableItem(drop)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().map(Holder::value).map(Block.class::cast)::iterator;
    }
}
