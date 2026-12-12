package com.fusionflux.gravity_api.util;

import com.fusionflux.gravity_api.GravityChangerMod;
import com.fusionflux.gravity_api.util.networking.BasePacketPayload;
import com.fusionflux.gravity_api.util.networking.ClientboundPacketPayload;
import com.fusionflux.gravity_api.util.networking.ServerboundPacketPayload;
import com.fusionflux.gravity_api.util.packet.DefaultGravityPacket;
import com.fusionflux.gravity_api.util.packet.DefaultGravityStrengthPacket;
import com.fusionflux.gravity_api.util.packet.InvertGravityPacket;
import com.fusionflux.gravity_api.util.packet.OverwriteGravityPacket;
import com.fusionflux.gravity_api.util.packet.GravityPacket;
import com.fusionflux.gravity_api.util.packet.UpdateGravityPacket;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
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

    public boolean isClientbound() {
        return ClientboundPacketPayload.class.isAssignableFrom(this.type.clazz);
    }

    public static void registerPackets() {
        for (GravityPackets packet : values()) {
            packet.type.register();
        }
    }

    private record PacketType<T extends BasePacketPayload>(CustomPacketPayload.Type<T> type, Class<T> clazz, StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        @SuppressWarnings("unchecked")
        public void register() {
            boolean clientbound = ClientboundPacketPayload.class.isAssignableFrom(this.clazz);
            boolean serverbound = ServerboundPacketPayload.class.isAssignableFrom(this.clazz);
            if (clientbound) {
                PacketType<ClientboundPacketPayload> casted = (PacketType<ClientboundPacketPayload>) this;
                PayloadTypeRegistry.playS2C().register(casted.type, casted.codec);
            }
            if (serverbound) {
                PacketType<ServerboundPacketPayload> casted = (PacketType<ServerboundPacketPayload>) this;
                PayloadTypeRegistry.playC2S().register(casted.type, casted.codec);
                ServerPlayNetworking.registerGlobalReceiver(casted.type, ServerboundPacketPayload::handle);
            }
        }
    }
}

