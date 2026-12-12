package dev.munebase.gravity_api.util.networking;

import dev.munebase.gravity_api.GravityChangerMod;
import dev.munebase.gravity_api.util.GravityComponent;
import dev.munebase.gravity_api.util.GravityPacketSender;
import dev.munebase.gravity_api.util.NetworkUtil;
import dev.munebase.gravity_api.util.packet.GravityPacket;
import net.minecraft.server.level.ServerPlayer;

public non-sealed interface ServerboundPacketPayload extends BasePacketPayload {
	/**
	 * Called on the main server thread, after the packet's verifier accepted it.
	 */
	void handle(ServerPlayer player, GravityComponent gc);

	/** Called on the main server thread. */
	static <T extends ServerboundPacketPayload> void handle(T packet, ServerPlayer player) {
		GravityPacket gp = (GravityPacket) packet;
		NetworkUtil.getGravityComponent(player).ifPresent(gc -> {
			if (!gp.verify(player)) {
				GravityChangerMod.LOGGER.info("VerifierFunction returned FALSE");
				NetworkUtil.sendFullState(player, player, gp.getRotationParameters(), false);
				return;
			}
			packet.handle(player, gc);
			gp.entityId = player.getId(); // clients send -1; trackers need to know whose gravity changed
			GravityPacketSender.sendToClientsTrackingEntity(player, packet);
		});
	}
}
