package terraformoss.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import terraformoss.Terraformoss;

/**
 * Client → server: "select {@code recipeId} in the processing machine of my open menu {@code containerId}".
 * Carries the recipe id (not a list index) so the server applies exactly what the player clicked.
 */
public record SelectRecipePayload(int containerId, ResourceLocation recipeId) implements CustomPacketPayload {
    public static final Type<SelectRecipePayload> TYPE = new Type<>(Terraformoss.id("select_recipe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectRecipePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SelectRecipePayload::containerId,
            ResourceLocation.STREAM_CODEC, SelectRecipePayload::recipeId,
            SelectRecipePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
