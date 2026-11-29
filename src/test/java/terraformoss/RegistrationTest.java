package terraformoss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.Test;
import terraformoss.registry.ModBlocks;
import terraformoss.registry.ModItems;

/** Runs inside the ModDevGradle unit-test environment, where Terraformoss is loaded and registries are frozen. */
class RegistrationTest {
    @Test
    void idUsesModNamespace() {
        assertEquals("terraformoss:moss_ball", Terraformoss.id("moss_ball").toString());
    }

    @Test
    void mossBallsAreRegisteredWithStackSize64() {
        assertEquals(6, ModItems.MOSS_BALLS.size());
        assertEquals(Terraformoss.id("moss_ball"), BuiltInRegistries.ITEM.getKey(ModItems.MOSS_BALL.get()));
        ModItems.MOSS_BALLS.forEach(item -> assertEquals(64, item.get().getDefaultMaxStackSize()));
    }

    @Test
    void mossStones2To16KeepTheirIdsAndHaveBlockItems() {
        assertEquals(15, ModBlocks.mossStones().size());
        for (int fold = 2; fold <= 16; fold++) {
            assertEquals(Terraformoss.id("moss_stone_" + fold),
                    BuiltInRegistries.BLOCK.getKey(ModBlocks.mossStone(fold).get()));
            assertSame(ModBlocks.mossStone(fold).get(), ModItems.mossStone(fold).get().getBlock());
        }
    }

    @Test
    void sevenOresWithBlockItems() {
        assertEquals(7, ModBlocks.ORES.size());
        for (int i = 0; i < ModBlocks.ORES.size(); i++) {
            assertSame(ModBlocks.ORES.get(i).get(), ModItems.ORE_ITEMS.get(i).get().getBlock());
        }
    }
}
