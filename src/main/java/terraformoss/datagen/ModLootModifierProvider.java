package terraformoss.datagen;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.advancements.critereon.EnchantmentPredicate;
import net.minecraft.advancements.critereon.ItemEnchantmentsPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.ItemSubPredicates;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import terraformoss.Terraformoss;
import terraformoss.content.item.HammerItem;
import terraformoss.loot.ReplaceDropsModifier;
import terraformoss.registry.ModItems;

/** Global loot modifiers → data/terraformoss/loot_modifiers/ + data/neoforge/loot_modifiers/global_loot_modifiers.json. */
final class ModLootModifierProvider extends GlobalLootModifierProvider {
    ModLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, Terraformoss.MOD_ID);
    }

    @Override
    protected void start() {
        HolderLookup.RegistryLookup<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        LootItemCondition.Builder silkTouch = MatchTool.toolMatches(ItemPredicate.Builder.item()
                .withSubPredicate(ItemSubPredicates.ENCHANTMENTS, ItemEnchantmentsPredicate.enchantments(List.of(
                        new EnchantmentPredicate(enchantments.getOrThrow(Enchantments.SILK_TOUCH),
                                MinMaxBounds.Ints.atLeast(1))))));
        // Vanilla moss block broken with the moss hammer (without silk touch) → 2-3 moss balls (user request).
        add("moss_block_with_hammer", new ReplaceDropsModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.MOSS_BLOCK).build(),
                MatchTool.toolMatches(ItemPredicate.Builder.item().of(ModItems.HAMMER.get())).build(),
                silkTouch.invert().build()
        }, ModItems.MOSS_BALL.get(), UniformInt.of(HammerItem.MOSS_BLOCK_MIN_DROPS, HammerItem.MOSS_BLOCK_MAX_DROPS)));
    }
}
