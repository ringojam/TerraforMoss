package terraformoss.registry;

import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import terraformoss.Terraformoss;
import terraformoss.loot.ReplaceDropsModifier;

/** Global loot modifier serializers (Phase 6). */
public final class ModLootModifiers {
    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Terraformoss.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<ReplaceDropsModifier>>
            REPLACE_DROPS = LOOT_MODIFIER_SERIALIZERS.register("replace_drops", () -> ReplaceDropsModifier.CODEC);

    private ModLootModifiers() {
    }
}
