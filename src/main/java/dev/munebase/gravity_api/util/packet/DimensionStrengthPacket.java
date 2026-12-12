package dev.munebase.gravity_api.util.packet;

import dev.munebase.gravity_api.GravityChangerMod;
import dev.munebase.gravity_api.util.GravityAttachments;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the gravity strength of the dimension the player is in. */
public record DimensionStrengthPacket(double strength) implements CustomPacketPayload {
    public static final Type<DimensionStrengthPacket> TYPE = new Type<>(GravityChangerMod.asResource("dimension_strength"));
    public static final StreamCodec<ByteBuf, DimensionStrengthPacket> STREAM_CODEC =
            ByteBufCodecs.DOUBLE.map(DimensionStrengthPacket::new, DimensionStrengthPacket::strength);

    public static void handle(DimensionStrengthPacket packet, IPayloadContext context) {
        context.player().level().getData(GravityAttachments.DIMENSION_STRENGTH).receiveSync(packet.strength());
    }

    @Override
    public Type<DimensionStrengthPacket> type() {
        return TYPE;
    }
}
