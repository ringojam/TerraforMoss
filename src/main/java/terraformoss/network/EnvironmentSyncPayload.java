package terraformoss.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import terraformoss.Terraformoss;

/**
 * Server → client: environment at the player's position (for the HUD) as level values (temperature -3..3,
 * humidity -2..2). {@code valid} = fully loaded range.
 */
public record EnvironmentSyncPayload(int temperature, int humidity, boolean valid) implements CustomPacketPayload {
    public static final Type<EnvironmentSyncPayload> TYPE = new Type<>(Terraformoss.id("environment_sync"));

    public static final StreamCodec<ByteBuf, EnvironmentSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EnvironmentSyncPayload::temperature,
            ByteBufCodecs.VAR_INT, EnvironmentSyncPayload::humidity,
            ByteBufCodecs.BOOL, EnvironmentSyncPayload::valid,
            EnvironmentSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
