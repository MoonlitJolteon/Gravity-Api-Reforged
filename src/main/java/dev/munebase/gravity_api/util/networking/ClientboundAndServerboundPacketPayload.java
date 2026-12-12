package dev.munebase.gravity_api.util.networking;

import dev.munebase.gravity_api.util.GravityComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public interface ClientboundAndServerboundPacketPayload extends ClientboundPacketPayload, ServerboundPacketPayload {
    @Override
    default void handle(Player player, GravityComponent gc) {
        handleBoth(player, gc);
    }

    @Override
    default void handle(ServerPlayer player, GravityComponent gc) {
        handleBoth(player, gc);
    }

    void handleBoth(Player player, GravityComponent gc);
}
