package terraformoss.recipe;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import terraformoss.core.energy.MoeUnits;

/** Strict codecs shared by Terraformoss machine recipes. */
public final class RecipeCodecs {
    /** Positive long (1.21.1 ExtraCodecs has no positive-long codec). */
    public static final Codec<Long> POSITIVE_LONG = Codec.LONG.validate(value -> value > 0
            ? DataResult.success(value) : DataResult.error(() -> "Value must be positive: " + value));

    /**
     * Required energy in μMoE: {@code "required_moe": n} (n >= 1).
     *
     * <p>Migration: the Phase 2 field {@code "required_work"} (WU) is still accepted and read 1:1 as μMoE.
     * Giving both fields is an error. Encoding always writes {@code required_moe}.
     */
    public static final MapCodec<Long> REQUIRED_MOE = Codec.mapPair(
                    POSITIVE_LONG.optionalFieldOf("required_moe"),
                    POSITIVE_LONG.optionalFieldOf("required_work"))
            .flatXmap(RecipeCodecs::decodeRequiredMoe,
                    value -> DataResult.success(Pair.of(Optional.of(value), Optional.empty())));

    /**
     * Recipe result stack: {@code {"id": ..., "count": n, "components": {...}}}.
     *
     * <p>Same JSON shape as vanilla {@code ItemStack.CODEC}, but stricter: vanilla silently replaces an invalid
     * count (e.g. 0) with 1 ({@code .orElse(1)}). Here a present count must be >= 1 and <= the item's max stack
     * size; air and unknown ids are rejected.
     */
    public static final Codec<ItemStack> RESULT = RecordCodecBuilder.<ItemStack>create(instance -> instance.group(
            ItemStack.ITEM_NON_AIR_CODEC.fieldOf("id").forGetter(ItemStack::getItemHolder),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(ItemStack::getCount),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY)
                    .forGetter(ItemStack::getComponentsPatch)
    ).apply(instance, ItemStack::new)).validate(stack -> stack.getCount() <= stack.getMaxStackSize()
            ? DataResult.success(stack)
            : DataResult.error(() -> "Result count " + stack.getCount() + " exceeds max stack size " + stack.getMaxStackSize()));

    private RecipeCodecs() {
    }

    private static DataResult<Long> decodeRequiredMoe(Pair<Optional<Long>, Optional<Long>> fields) {
        Optional<Long> moe = fields.getFirst();
        Optional<Long> legacyWork = fields.getSecond();
        if (moe.isPresent() && legacyWork.isPresent()) {
            return DataResult.error(() -> "Use only \"required_moe\" (\"required_work\" is the legacy name)");
        }
        if (moe.isPresent()) {
            return DataResult.success(moe.get());
        }
        return legacyWork.map(wu -> DataResult.success(wu * MoeUnits.MICRO_PER_LEGACY_WU))
                .orElseGet(() -> DataResult.error(() -> "Missing \"required_moe\""));
    }
}
