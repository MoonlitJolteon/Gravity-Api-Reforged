package com.fusionflux.gravity_api.util;

import com.fusionflux.gravity_api.api.GravityChangerAPI;
import com.fusionflux.gravity_api.api.RotationParameters;
import com.fusionflux.gravity_api.util.packet.DefaultGravityPacket;
import com.fusionflux.gravity_api.util.packet.DefaultGravityStrengthPacket;
import com.fusionflux.gravity_api.util.packet.InvertGravityPacket;
import com.fusionflux.gravity_api.util.packet.OverwriteGravityPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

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

    /** Sends the entity's whole gravity state, to itself only (a rejected client change) or to it and every tracker. */
    public static void sendFullState(Entity entity, boolean onlySelf, RotationParameters rp, boolean initialGravity) {
        getGravityComponent(entity).ifPresent(gc -> {
            int id = entity.getId();
            for (CustomPacketPayload payload : List.of(
                    new OverwriteGravityPacket(id, gc.getGravity(), initialGravity),
                    new DefaultGravityPacket(id, gc.getDefaultGravityDirection(), rp, initialGravity),
                    new InvertGravityPacket(id, gc.getInvertGravity(), rp, initialGravity),
                    new DefaultGravityStrengthPacket(id, gc.getGravityStrength()))) {
                if (onlySelf) GravityPacketSender.sendToClient((ServerPlayer) entity, payload);
                else GravityPacketSender.sendToClientsTrackingAndSelf(entity, payload);
            }
        });
    }
}
