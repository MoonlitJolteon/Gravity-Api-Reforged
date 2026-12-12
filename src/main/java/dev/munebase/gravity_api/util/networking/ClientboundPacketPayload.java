package dev.munebase.gravity_api.util.networking;

import dev.munebase.gravity_api.util.GravityComponent;
import net.minecraft.world.entity.player.Player;

public non-sealed interface ClientboundPacketPayload extends BasePacketPayload {
	/**
	 * Called on the main client thread with the local player.
	 */
	void handle(Player player, GravityComponent gc);
}
