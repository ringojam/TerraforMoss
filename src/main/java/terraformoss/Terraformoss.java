package terraformoss;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import terraformoss.dev.DevContent;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModCreativeTabs;
import terraformoss.registry.ModItems;

@Mod(Terraformoss.MOD_ID)
public final class Terraformoss {
    /** The single source of truth for the mod id. Never repeat the literal elsewhere. */
    public static final String MOD_ID = "terraformoss";

    public Terraformoss(IEventBus modEventBus) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        DevContent.register(modEventBus);
    }

    /** Creates a {@code terraformoss:<path>} resource location. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
