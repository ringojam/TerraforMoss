package terraformoss;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import terraformoss.registry.BuildingBlocks;
import terraformoss.registry.ModBlockEntities;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModCreativeTabs;
import terraformoss.registry.ModItems;
import terraformoss.registry.ModLootModifiers;
import terraformoss.registry.ModMenus;
import terraformoss.registry.ModRecipes;

@Mod(Terraformoss.MOD_ID)
public final class Terraformoss {
    /** The single source of truth for the mod id. Never repeat the literal elsewhere. */
    public static final String MOD_ID = "terraformoss";

    public Terraformoss(IEventBus modEventBus) {
        BuildingBlocks.init(); // adds the building materials (Phase B1) to ModBlocks.BLOCKS / ModItems.ITEMS
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModMenus.MENU_TYPES.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        ModLootModifiers.LOOT_MODIFIER_SERIALIZERS.register(modEventBus);
    }

    /** Creates a {@code terraformoss:<path>} resource location. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
