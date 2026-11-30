package terraformoss.recipe;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import terraformoss.core.energy.MoeUnits;
import terraformoss.core.environment.EnvironmentCondition;
import terraformoss.core.environment.HumidityLevel;
import terraformoss.core.environment.RandomTickChance;
import terraformoss.core.environment.TemperatureLevel;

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

    /** Temperature level by id ("freezing" .. "scorching"). */
    public static final Codec<TemperatureLevel> TEMPERATURE_LEVEL = Codec.STRING.comapFlatMap(id -> {
        TemperatureLevel level = TemperatureLevel.byId(id);
        return level != null ? DataResult.success(level) : DataResult.error(() -> "Unknown temperature level: " + id);
    }, TemperatureLevel::id);

    /** Humidity level by id ("arid" .. "saturated"). */
    public static final Codec<HumidityLevel> HUMIDITY_LEVEL = Codec.STRING.comapFlatMap(id -> {
        HumidityLevel level = HumidityLevel.byId(id);
        return level != null ? DataResult.success(level) : DataResult.error(() -> "Unknown humidity level: " + id);
    }, HumidityLevel::id);

    private static final Codec<TemperatureLevel> TEMPERATURE = TEMPERATURE_LEVEL;
    private static final Codec<HumidityLevel> HUMIDITY = HUMIDITY_LEVEL;

    /**
     * Optional environment condition: {@code {"min_temperature", "max_temperature", "min_humidity",
     * "max_humidity"}} with level ids, each optional (missing = no limit); min > max is an error.
     */
    public static final Codec<EnvironmentCondition> ENVIRONMENT = RecordCodecBuilder.<EnvironmentCondition>create(
            instance -> instance.group(
                    TEMPERATURE.optionalFieldOf("min_temperature").forGetter(EnvironmentCondition::minTemperature),
                    TEMPERATURE.optionalFieldOf("max_temperature").forGetter(EnvironmentCondition::maxTemperature),
                    HUMIDITY.optionalFieldOf("min_humidity").forGetter(EnvironmentCondition::minHumidity),
                    HUMIDITY.optionalFieldOf("max_humidity").forGetter(EnvironmentCondition::maxHumidity)
            ).apply(instance, EnvironmentCondition::new)).validate(condition -> {
                String error = condition.validate();
                return error == null ? DataResult.success(condition) : DataResult.error(() -> error);
            });

    /** {@link #ENVIRONMENT} with at least one bound (random-tick recipes: environmental transformation, drying). */
    public static final Codec<EnvironmentCondition> RESTRICTED_ENVIRONMENT = ENVIRONMENT.validate(condition ->
            condition.isRestricted() ? DataResult.success(condition)
                    : DataResult.error(() -> "The environment needs at least one bound"));

    /** Chance per random tick: 0 < chance <= 1. */
    public static final Codec<Float> CHANCE = Codec.FLOAT.validate(chance ->
            RandomTickChance.isValidChance(chance) ? DataResult.success(chance)
                    : DataResult.error(() -> "Chance must be > 0 and <= 1: " + chance));

    /** Levels travel as their explicit values (not ordinals). */
    private static final StreamCodec<ByteBuf, TemperatureLevel> TEMPERATURE_STREAM =
            ByteBufCodecs.VAR_INT.map(TemperatureLevel::of, TemperatureLevel::value);
    private static final StreamCodec<ByteBuf, HumidityLevel> HUMIDITY_STREAM =
            ByteBufCodecs.VAR_INT.map(HumidityLevel::of, HumidityLevel::value);

    public static final StreamCodec<ByteBuf, EnvironmentCondition> ENVIRONMENT_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(TEMPERATURE_STREAM), EnvironmentCondition::minTemperature,
            ByteBufCodecs.optional(TEMPERATURE_STREAM), EnvironmentCondition::maxTemperature,
            ByteBufCodecs.optional(HUMIDITY_STREAM), EnvironmentCondition::minHumidity,
            ByteBufCodecs.optional(HUMIDITY_STREAM), EnvironmentCondition::maxHumidity,
            EnvironmentCondition::new);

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
