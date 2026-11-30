package terraformoss.datagen;

import java.util.Set;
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
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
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
    }

    private LootTable.Builder mossOreDrops(Block ore) {
        HolderLookup.RegistryLookup<Enchantment> enchantments =
                registries.lookupOrThrow(Registries.ENCHANTMENT);
        return createSilkTouchDispatchTable(ore, (LootPoolEntryContainer.Builder<?>) applyExplosionDecay(ore,
                LootItem.lootTableItem(ModItems.MOSS_BALL.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2.0F, 4.0F)))
                        .apply(ApplyBonusCount.addOreBonusCount(enchantments.getOrThrow(Enchantments.FORTUNE)))));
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
