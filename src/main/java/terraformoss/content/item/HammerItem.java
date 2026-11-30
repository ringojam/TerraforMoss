package terraformoss.content.item;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import terraformoss.Terraformoss;
import terraformoss.registry.ModTags;

/**
 * 苔ハンマー (moss hammer, Phase 6, item id {@code hammer}): a crafting tool and a mining tool in one.
 *
 * <p>Mining: the vanilla stone pickaxe (tier {@link Tiers#STONE}: durability 131, speed 4.0, cannot drop
 * {@code #incorrect_for_stone_tool}, mines {@code #mineable/pickaxe}) through the vanilla {@link Tool} data
 * component, with one extra rule in front: blocks in {@code #terraformoss:hammer_fast_breaking} (only
 * {@code minecraft:obsidian}) break at {@link #FAST_BREAKING_SPEED}. That rule sets the speed only; whether a
 * block drops still follows the stone rules (obsidian does not drop). To make obsidian drop later, add a rule with
 * {@code correctForDrops = true} for that tag in front of the stone rules. No area mining, no custom mining system,
 * no change to any other tool or block.
 *
 * <p>Same as {@code PickaxeItem(Tiers.STONE)} except for the tool component (DiggerItem would force the plain stone
 * tool, so this extends TieredItem and repeats DiggerItem's two attack methods).
 *
 * <p>Crafting: damaged by {@code ToolCraftingRecipe} (1 durability per craft), never by this class.
 *
 * <p><b>Cannot be repaired</b> (user request): no repair material (anvil), {@code setNoRepair} (crafting-grid
 * repair recipe and grindstone merge), {@link AnvilRepairBlocker} (anvil merge of two hammers) and Mending is not
 * applicable. Other enchantments stay possible.
 */
public class HammerItem extends TieredItem {
    /** Mining speed on {@code #terraformoss:hammer_fast_breaking} (provisional). */
    public static final float FAST_BREAKING_SPEED = 50.0F;
    /** Same attack values as the vanilla stone pickaxe (provisional). */
    public static final float ATTACK_DAMAGE = 1.0F;
    public static final float ATTACK_SPEED = -2.8F;
    /**
     * Moss balls dropped by moss ore (and deepslate moss ore) mined with the hammer, before fortune (provisional,
     * twice the 2-4 of other pickaxes; user request "more drops"). Used by the loot table datagen and JEI.
     */
    public static final int MOSS_ORE_MIN_DROPS = 4;
    public static final int MOSS_ORE_MAX_DROPS = 8;
    /**
     * Moss balls from a vanilla moss block broken with the hammer (user request), instead of the block itself.
     * Silk touch keeps the block. Implemented as a global loot modifier ({@code ReplaceDropsModifier}).
     */
    public static final int MOSS_BLOCK_MIN_DROPS = 2;
    public static final int MOSS_BLOCK_MAX_DROPS = 3;

    public HammerItem(Properties properties) {
        super(Tiers.STONE, properties.setNoRepair().component(DataComponents.TOOL, tool())
                .attributes(DiggerItem.createAttributes(Tiers.STONE, ATTACK_DAMAGE, ATTACK_SPEED)));
    }

    /** The stone-pickaxe tool with the fast-breaking rule first (the first rule with a speed wins). */
    public static Tool tool() {
        Tool stone = Tiers.STONE.createToolProperties(BlockTags.MINEABLE_WITH_PICKAXE);
        List<Tool.Rule> rules = new ArrayList<>();
        rules.add(Tool.Rule.overrideSpeed(ModTags.Blocks.HAMMER_FAST_BREAKING, FAST_BREAKING_SPEED));
        rules.addAll(stone.rules());
        return new Tool(List.copyOf(rules), stone.defaultMiningSpeed(), stone.damagePerBlock());
    }

    /** No repair material at all (the stone tier would accept cobblestone etc.). */
    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return false;
    }

    /** Mending would repair it with experience, so it is not applicable (enchanting table, anvil, books). */
    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return !enchantment.is(Enchantments.MENDING) && super.supportsEnchantment(stack, enchantment);
    }

    /**
     * The anvil merges two damaged items of the same kind without checking {@code isRepairable}; this cancels that
     * for every non-repairable damageable item (output empty). Renaming and enchanting with books are unaffected.
     */
    @EventBusSubscriber(modid = Terraformoss.MOD_ID)
    public static final class AnvilRepairBlocker {
        private AnvilRepairBlocker() {
        }

        @SubscribeEvent
        public static void onAnvilUpdate(AnvilUpdateEvent event) {
            ItemStack left = event.getLeft();
            if (left.isDamageableItem() && !left.isRepairable() && event.getRight().is(left.getItem())) {
                event.setCanceled(true);
            }
        }
    }

    /** Behaves like a pickaxe for NeoForge item abilities. */
    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility itemAbility) {
        return ItemAbilities.DEFAULT_PICKAXE_ACTIONS.contains(itemAbility);
    }

    // Same as DiggerItem: hitting an entity costs 2 durability.
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(2, attacker, EquipmentSlot.MAINHAND);
    }
}
