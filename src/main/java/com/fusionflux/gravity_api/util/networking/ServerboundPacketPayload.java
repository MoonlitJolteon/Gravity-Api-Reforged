package com.fusionflux.gravity_api.util.networking;

import com.fusionflux.gravity_api.GravityChangerMod;
import com.fusionflux.gravity_api.util.GravityComponent;
import com.fusionflux.gravity_api.util.GravityPacketSender;
import com.fusionflux.gravity_api.util.NetworkUtil;
import com.fusionflux.gravity_api.util.packet.GravityPacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public non-sealed interface ServerboundPacketPayload extends BasePacketPayload {
	/**
	 * Called on the main server thread, after the packet's verifier accepted it.
	 */
	void handle(ServerPlayer player, GravityComponent gc);

	static <T extends ServerboundPacketPayload> void handle(T packet, ServerPlayNetworking.Context ctx) {
		ServerPlayer player = ctx.player();
		GravityPacket gp = (GravityPacket) packet;
		ctx.server().execute(() ->
			NetworkUtil.getGravityComponent(player).ifPresent(gc -> {
				if (!gp.verify(player)) {
					GravityChangerMod.LOGGER.info("VerifierFunction returned FALSE");
					NetworkUtil.sendFullState(player, true, gp.getRotationParameters(), false);
					return;
				}
				packet.handle(player, gc);
				gp.entityId = player.getId(); // clients send -1; trackers need to know whose gravity changed
				GravityPacketSender.sendToClientsTrackingEntity(player, packet);
			})
		);
	}
}
