package com.fusionflux.gravity_api.client;

import com.fusionflux.gravity_api.util.GravityPackets;
import com.fusionflux.gravity_api.util.NetworkUtil;
import com.fusionflux.gravity_api.util.networking.ClientboundPacketPayload;
import com.fusionflux.gravity_api.util.packet.GravityPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client-only half of the packet setup: kept out of common classes so dedicated servers never load client code. */
public class GravityChangerClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (GravityPackets packet : GravityPackets.values()) {
            if (packet.isClientbound()) {
                ClientPlayNetworking.registerGlobalReceiver(packet.<ClientboundPacketPayload>getType(), GravityChangerClient::receive);
            }
        }
    }

    private static void receive(ClientboundPacketPayload payload, ClientPlayNetworking.Context ctx) {
        ctx.client().execute(() ->
            NetworkUtil.getGravityComponent(ctx.client().level, ((GravityPacket) payload).entityId)
                .ifPresent(gc -> payload.handle(ctx.player(), gc))
        );
    }
}
