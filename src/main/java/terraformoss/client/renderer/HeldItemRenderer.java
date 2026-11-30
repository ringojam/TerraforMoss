package terraformoss.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import terraformoss.content.blockentity.ItemHolderBlockEntity;

/**
 * Draws the item held by a primitive station lying flat on its surface (Phase 7: drying rack shelf, cutting
 * board). Client only; uses the vanilla item renderer. Nothing is drawn for an empty holder. Blocks with a
 * horizontal FACING turn the item with them.
 */
public final class HeldItemRenderer implements BlockEntityRenderer<ItemHolderBlockEntity> {
    private static final float SCALE = 0.5F;

    private final ItemRenderer itemRenderer;
    /** Height of the surface the item lies on, in blocks. */
    private final float surface;

    public HeldItemRenderer(BlockEntityRendererProvider.Context context, float surface) {
        this.itemRenderer = context.getItemRenderer();
        this.surface = surface;
    }

    @Override
    public void render(ItemHolderBlockEntity holder, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        ItemStack item = holder.getItem();
        if (item.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.5, surface + 0.02, 0.5);
        BlockState state = holder.getBlockState();
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            poseStack.mulPose(Axis.YP.rotationDegrees(-state.getValue(HorizontalDirectionalBlock.FACING).toYRot()));
        }
        poseStack.mulPose(Axis.XP.rotationDegrees(90)); // lying flat
        poseStack.scale(SCALE, SCALE, SCALE);
        itemRenderer.renderStatic(item, ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer,
                holder.getLevel(), (int) holder.getBlockPos().asLong());
        poseStack.popPose();
    }
}
