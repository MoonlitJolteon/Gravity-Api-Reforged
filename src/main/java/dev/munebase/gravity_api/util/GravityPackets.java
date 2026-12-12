package dev.munebase.gravity_api.util;

import dev.munebase.gravity_api.GravityChangerMod;
import dev.munebase.gravity_api.util.networking.BasePacketPayload;
import dev.munebase.gravity_api.util.networking.ClientboundPacketPayload;
import dev.munebase.gravity_api.util.networking.ServerboundPacketPayload;
import dev.munebase.gravity_api.util.packet.DefaultGravityPacket;
import dev.munebase.gravity_api.util.packet.DimensionStrengthPacket;
import dev.munebase.gravity_api.util.packet.DefaultGravityStrengthPacket;
import dev.munebase.gravity_api.util.packet.InvertGravityPacket;
import dev.munebase.gravity_api.util.packet.OverwriteGravityPacket;
import dev.munebase.gravity_api.util.packet.GravityPacket;
import dev.munebase.gravity_api.util.packet.UpdateGravityPacket;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;
import java.util.Optional;

public enum GravityPackets implements BasePacketPayload.PacketTypeProvider {
    // Client to Server & Server to Client
    DEFAULT_GRAVITY_PACKET(DefaultGravityPacket.class, DefaultGravityPacket.STREAM_CODEC),
    DEFAULT_GRAVITY_STRENGTH_PACKET(DefaultGravityStrengthPacket.class, DefaultGravityStrengthPacket.STREAM_CODEC),
    INVERT_GRAVITY_PACKET(InvertGravityPacket.class, InvertGravityPacket.STREAM_CODEC),
    OVERWRITE_GRAVITY_PACKET(OverwriteGravityPacket.class, OverwriteGravityPacket.STREAM_CODEC),
    UPDATE_GRAVITY_PACKET(UpdateGravityPacket.class, UpdateGravityPacket.STREAM_CODEC)
    ;
    
    private final PacketType<?> type;

    <T extends BasePacketPayload> GravityPackets(Class<T> clazz, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        String name = this.name().toLowerCase(Locale.ROOT);
        this.type = new PacketType<>(
                new CustomPacketPayload.Type<>(GravityChangerMod.asResource(name)),
                clazz, withVerifier(codec)
        );
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends CustomPacketPayload> CustomPacketPayload.Type<T> getType() {
        return (CustomPacketPayload.Type<T>) this.type.type;
    }

    private static final StreamCodec<ByteBuf, Optional<ResourceLocation>> VERIFIER_ID = ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC);

    /** Prefixes every packet with its verifier fields (empty when the server sends), so one codec serves both directions. */
    private static <T extends BasePacketPayload> StreamCodec<RegistryFriendlyByteBuf, T> withVerifier(StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        return StreamCodec.of((buf, packet) -> {
            GravityPacket gp = (GravityPacket) packet;
            VERIFIER_ID.encode(buf, Optional.ofNullable(gp.verifier));
            ByteBufCodecs.BYTE_ARRAY.encode(buf, gp.verifierInfo);
            codec.encode(buf, packet);
        }, buf -> {
            Optional<ResourceLocation> verifier = VERIFIER_ID.decode(buf);
            byte[] info = ByteBufCodecs.BYTE_ARRAY.decode(buf);
            T packet = codec.decode(buf);
            ((GravityPacket) packet).verifier = verifier.orElse(null);
            ((GravityPacket) packet).verifierInfo = info;
            return packet;
        });
    }

    public static void registerPackets(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        for (GravityPackets packet : values()) {
            packet.type.register(registrar);
        }
        registrar.playToClient(DimensionStrengthPacket.TYPE, DimensionStrengthPacket.STREAM_CODEC, DimensionStrengthPacket::handle);
    }

    /** Runs on the main thread of whichever side received the packet. */
    private static void handle(BasePacketPayload payload, IPayloadContext context) {
        if (context.flow() == PacketFlow.CLIENTBOUND) {
            NetworkUtil.getGravityComponent(context.player().level(), ((GravityPacket) payload).entityId)
                    .ifPresent(gc -> ((ClientboundPacketPayload) payload).handle(context.player(), gc));
        } else {
            ServerboundPacketPayload.handle((ServerboundPacketPayload) payload, (ServerPlayer) context.player());
        }
    }

    private record PacketType<T extends BasePacketPayload>(CustomPacketPayload.Type<T> type, Class<T> clazz, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        public void register(PayloadRegistrar registrar) {
            boolean clientbound = ClientboundPacketPayload.class.isAssignableFrom(this.clazz);
            boolean serverbound = ServerboundPacketPayload.class.isAssignableFrom(this.clazz);
            if (clientbound && serverbound) registrar.playBidirectional(this.type, this.codec, GravityPackets::handle);
            else if (clientbound) registrar.playToClient(this.type, this.codec, GravityPackets::handle);
            else registrar.playToServer(this.type, this.codec, GravityPackets::handle);
        }
    }
}
