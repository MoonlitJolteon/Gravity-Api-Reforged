package dev.munebase.gravity_api.util;

import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.api.RotationParameters;
import dev.munebase.gravity_api.util.packet.DefaultGravityPacket;
import dev.munebase.gravity_api.util.packet.DefaultGravityStrengthPacket;
import dev.munebase.gravity_api.util.packet.InvertGravityPacket;
import dev.munebase.gravity_api.util.packet.OverwriteGravityPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;


public class NetworkUtil {
    //Access gravity component

    public static Optional<GravityComponent> getGravityComponent(Level level, int entityId) {
        if (level == null)
            return Optional.empty();
        
        Entity entity = level.getEntity(entityId);
        if (entity == null)
            return Optional.empty();
        
        return getGravityComponent(entity);
    }

    public static Optional<GravityComponent> getGravityComponent(Entity entity){
        GravityComponent gc = GravityChangerAPI.getGravityComponent(entity);
        if (gc == null)
            return Optional.empty();
        return Optional.of(gc);
    }

    /** Sends the entity's whole gravity state to one player, or (onlyTo null) to the entity and everyone tracking it. */
    public static void sendFullState(Entity entity, @Nullable ServerPlayer onlyTo, RotationParameters rp, boolean initialGravity) {
        getGravityComponent(entity).ifPresent(gc -> {
            int id = entity.getId();
            for (CustomPacketPayload payload : List.of(
                    new OverwriteGravityPacket(id, gc.getGravity(), initialGravity),
                    new DefaultGravityPacket(id, gc.getDefaultGravityDirection(), rp, initialGravity),
                    new InvertGravityPacket(id, gc.getInvertGravity(), rp, initialGravity),
                    new DefaultGravityStrengthPacket(id, gc.getGravityStrength()))) {
                if (onlyTo != null) GravityPacketSender.sendToClient(onlyTo, payload);
                else GravityPacketSender.sendToClientsTrackingAndSelf(entity, payload);
            }
        });
    }
}
