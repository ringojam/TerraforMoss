package terraformoss.loot;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Global loot modifier {@code terraformoss:replace_drops}: when all conditions match, the drops are replaced by
 * {@code count} × {@code result}. Used to change drops of vanilla blocks without overriding their loot tables
 * (Phase 6: vanilla moss block broken with the moss hammer → 2-3 moss balls).
 *
 * <pre>{@code
 * { "type": "terraformoss:replace_drops", "conditions": [...], "result": "terraformoss:moss_ball",
 *   "count": { "type": "minecraft:uniform", "min_inclusive": 2, "max_inclusive": 3 } }
 * }</pre>
 */
public final class ReplaceDropsModifier extends LootModifier {
    public static final MapCodec<ReplaceDropsModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance)
            .and(BuiltInRegistries.ITEM.byNameCodec().fieldOf("result").forGetter(modifier -> modifier.result))
            .and(IntProvider.POSITIVE_CODEC.fieldOf("count").forGetter(modifier -> modifier.count))
            .apply(instance, ReplaceDropsModifier::new));

    private final Item result;
    private final IntProvider count;

    public ReplaceDropsModifier(LootItemCondition[] conditions, Item result, IntProvider count) {
        super(conditions);
        this.result = result;
        this.count = count;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        generatedLoot.clear();
        generatedLoot.add(new ItemStack(result, count.sample(context.getRandom())));
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
