package terraformoss.datagen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.heightproviders.TrapezoidHeight;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import terraformoss.Terraformoss;
import terraformoss.registry.ModBlocks;

/**
 * Ore world generation: configured features, placed features and NeoForge biome modifiers (datagen only).
 *
 * <p>All numbers below are PROVISIONAL balance values (see docs/implementation-status.md). Change them here and
 * re-run {@code runData}. Note: "count" is the number of placement attempts per chunk, not the number of ore blocks.
 * Generation only happens in newly generated chunks.
 */
final class ModOreGeneration {
    // ---- Tunable parameters -------------------------------------------------------------------------

    // 苔鉱石: Y -64..128, concentrated in Y 0..64 (trapezoid plateau), vein size 12, 16 attempts/chunk
    private static final int MOSS_ORE_VEIN_SIZE = 12;
    private static final int MOSS_ORE_COUNT = 16;
    private static final int MOSS_ORE_MIN_Y = -64;
    private static final int MOSS_ORE_MAX_Y = 128;
    private static final int MOSS_ORE_PLATEAU = 64; // centred on (min+max)/2 = 32 → plateau Y 0..64

    // 高密度苔鉱石: Y -64..32 uniform, vein size 6, 8 attempts/chunk
    // Target: about the same block count as vanilla overworld gold (excl. badlands). Spec start value 6 measured
    // 20.1 blocks/chunk vs gold 25.7 (2026-11-30); raised to 8 (expected ~26.8, not re-measured yet).
    private static final int DENSE_MOSS_ORE_VEIN_SIZE = 6;
    private static final int DENSE_MOSS_ORE_COUNT = 8;
    private static final int DENSE_MOSS_ORE_MIN_Y = -64;
    private static final int DENSE_MOSS_ORE_MAX_Y = 32;

    // 工業用苔鉱石: mirrors the four Minecraft 1.21.1 diamond features (OreFeatures / OrePlacements):
    //   small : size 4,  air-discard 0.5, count 7,          triangle(aboveBottom(-80), aboveBottom(80))
    //   medium: size 8,  air-discard 0.5, count 2,          uniform(absolute(-64), absolute(-4))
    //   large : size 12, air-discard 0.7, rarity 1/9 chunk, triangle(aboveBottom(-80), aboveBottom(80))
    //   buried: size 8,  air-discard 1.0, count 4,          triangle(aboveBottom(-80), aboveBottom(80))
    // Independent features: vanilla diamond generation is untouched.

    // ネザー工業用苔鉱石: Y 10..110 uniform, vein size 4, 40 attempts/chunk, replaces netherrack
    private static final int NETHER_INDUSTRIAL_MOSS_ORE_VEIN_SIZE = 4;
    // Spec start value 6 gave 7.9 ore blocks/chunk (< ~23 for overworld industrial); 24 gave 17.4 (avg of 500 chunks,
    // 0.72 blocks/attempt, strongly biome dependent). Raised to 40 so the average clearly exceeds the overworld.
    private static final int NETHER_INDUSTRIAL_MOSS_ORE_COUNT = 40;
    private static final int NETHER_INDUSTRIAL_MOSS_ORE_MIN_Y = 10;
    private static final int NETHER_INDUSTRIAL_MOSS_ORE_MAX_Y = 110;

    // ---- Keys ---------------------------------------------------------------------------------------

    private static final String[] INDUSTRIAL_VARIANTS = {"small", "medium", "large", "buried"};

    private ModOreGeneration() {
    }

    static RegistrySetBuilder registrySetBuilder() {
        return new RegistrySetBuilder()
                .add(Registries.CONFIGURED_FEATURE, ModOreGeneration::configuredFeatures)
                .add(Registries.PLACED_FEATURE, ModOreGeneration::placedFeatures)
                .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ModOreGeneration::biomeModifiers);
    }

    private static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        RuleTest stone = new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES);
        RuleTest deepslate = new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
        RuleTest netherrack = new BlockMatchTest(Blocks.NETHERRACK);

        List<OreConfiguration.TargetBlockState> moss = targets(stone, ModBlocks.MOSS_ORE.get(),
                deepslate, ModBlocks.DEEPSLATE_MOSS_ORE.get());
        List<OreConfiguration.TargetBlockState> dense = targets(stone, ModBlocks.DENSE_MOSS_ORE.get(),
                deepslate, ModBlocks.DEEPSLATE_DENSE_MOSS_ORE.get());
        List<OreConfiguration.TargetBlockState> industrial = targets(stone, ModBlocks.INDUSTRIAL_MOSS_ORE.get(),
                deepslate, ModBlocks.DEEPSLATE_INDUSTRIAL_MOSS_ORE.get());

        ore(context, "moss_ore", new OreConfiguration(moss, MOSS_ORE_VEIN_SIZE));
        ore(context, "dense_moss_ore", new OreConfiguration(dense, DENSE_MOSS_ORE_VEIN_SIZE));
        ore(context, "industrial_moss_ore_small", new OreConfiguration(industrial, 4, 0.5F));
        ore(context, "industrial_moss_ore_medium", new OreConfiguration(industrial, 8, 0.5F));
        ore(context, "industrial_moss_ore_large", new OreConfiguration(industrial, 12, 0.7F));
        ore(context, "industrial_moss_ore_buried", new OreConfiguration(industrial, 8, 1.0F));
        ore(context, "nether_industrial_moss_ore", new OreConfiguration(netherrack,
                ModBlocks.NETHER_INDUSTRIAL_MOSS_ORE.get().defaultBlockState(), NETHER_INDUSTRIAL_MOSS_ORE_VEIN_SIZE));
    }

    private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        HeightRangePlacement diamondTriangle =
                HeightRangePlacement.triangle(VerticalAnchor.aboveBottom(-80), VerticalAnchor.aboveBottom(80));

        place(context, "moss_ore", CountPlacement.of(MOSS_ORE_COUNT), HeightRangePlacement.of(TrapezoidHeight.of(
                VerticalAnchor.absolute(MOSS_ORE_MIN_Y), VerticalAnchor.absolute(MOSS_ORE_MAX_Y), MOSS_ORE_PLATEAU)));
        place(context, "dense_moss_ore", CountPlacement.of(DENSE_MOSS_ORE_COUNT), HeightRangePlacement.uniform(
                VerticalAnchor.absolute(DENSE_MOSS_ORE_MIN_Y), VerticalAnchor.absolute(DENSE_MOSS_ORE_MAX_Y)));
        place(context, "industrial_moss_ore_small", CountPlacement.of(7), diamondTriangle);
        place(context, "industrial_moss_ore_medium", CountPlacement.of(2),
                HeightRangePlacement.uniform(VerticalAnchor.absolute(-64), VerticalAnchor.absolute(-4)));
        place(context, "industrial_moss_ore_large", RarityFilter.onAverageOnceEvery(9), diamondTriangle);
        place(context, "industrial_moss_ore_buried", CountPlacement.of(4), diamondTriangle);
        place(context, "nether_industrial_moss_ore", CountPlacement.of(NETHER_INDUSTRIAL_MOSS_ORE_COUNT),
                HeightRangePlacement.uniform(VerticalAnchor.absolute(NETHER_INDUSTRIAL_MOSS_ORE_MIN_Y),
                        VerticalAnchor.absolute(NETHER_INDUSTRIAL_MOSS_ORE_MAX_Y)));
    }

    /** One biome modifier per ore type, so each can be disabled/overridden independently by datapacks. */
    private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
        List<String> industrial = new ArrayList<>();
        for (String variant : INDUSTRIAL_VARIANTS) {
            industrial.add("industrial_moss_ore_" + variant);
        }
        addOres(context, "add_moss_ore", BiomeTags.IS_OVERWORLD, List.of("moss_ore"));
        addOres(context, "add_dense_moss_ore", BiomeTags.IS_OVERWORLD, List.of("dense_moss_ore"));
        addOres(context, "add_industrial_moss_ore", BiomeTags.IS_OVERWORLD, industrial);
        addOres(context, "add_nether_industrial_moss_ore", BiomeTags.IS_NETHER, List.of("nether_industrial_moss_ore"));
    }

    // ---- Helpers ------------------------------------------------------------------------------------

    private static List<OreConfiguration.TargetBlockState> targets(RuleTest stone, Block stoneOre,
                                                                   RuleTest deepslate, Block deepslateOre) {
        return List.of(OreConfiguration.target(stone, stoneOre.defaultBlockState()),
                OreConfiguration.target(deepslate, deepslateOre.defaultBlockState()));
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> configuredKey(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, Terraformoss.id(name));
    }

    private static ResourceKey<PlacedFeature> placedKey(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, Terraformoss.id(name));
    }

    private static void ore(BootstrapContext<ConfiguredFeature<?, ?>> context, String name, OreConfiguration config) {
        context.register(configuredKey(name), new ConfiguredFeature<>(Feature.ORE, config));
    }

    /** Same modifier order as vanilla OrePlacements: count/rarity → spread → height → biome filter. */
    private static void place(BootstrapContext<PlacedFeature> context, String name, PlacementModifier count,
                              PlacementModifier height) {
        HolderGetter<ConfiguredFeature<?, ?>> features = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(placedKey(name), new PlacedFeature(features.getOrThrow(configuredKey(name)),
                List.of(count, InSquarePlacement.spread(), height, BiomeFilter.biome())));
    }

    private static void addOres(BootstrapContext<BiomeModifier> context, String name, TagKey<Biome> biomes,
                                List<String> placedFeatures) {
        HolderGetter<PlacedFeature> placed = context.lookup(Registries.PLACED_FEATURE);
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, Terraformoss.id(name)),
                new BiomeModifiers.AddFeaturesBiomeModifier(
                        context.lookup(Registries.BIOME).getOrThrow(biomes),
                        HolderSet.direct(placedFeatures.stream().map(n -> placed.getOrThrow(placedKey(n))).toList()),
                        GenerationStep.Decoration.UNDERGROUND_ORES));
    }
}
