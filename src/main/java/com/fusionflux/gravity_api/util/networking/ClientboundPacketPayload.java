package com.fusionflux.gravity_api.util.networking;

import com.fusionflux.gravity_api.util.GravityComponent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.player.LocalPlayer;

public non-sealed interface ClientboundPacketPayload extends BasePacketPayload {
	/**
	 * Called on the main client thread (see GravityChangerClient).
	 * Make sure that implementations are also annotated, or else servers may crash.
	 */
	@Environment(EnvType.CLIENT)
	void handle(LocalPlayer player, GravityComponent gc);
}
