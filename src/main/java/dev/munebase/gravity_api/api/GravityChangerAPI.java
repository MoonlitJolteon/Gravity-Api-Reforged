package dev.munebase.gravity_api.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.level.Level;

import dev.munebase.gravity_api.GravityChangerMod;
import dev.munebase.gravity_api.RotationAnimation;
import dev.munebase.gravity_api.util.*;
import dev.munebase.gravity_api.util.packet.*;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import dev.munebase.gravity_api.config.GravityChangerConfig;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;


public abstract class GravityChangerAPI {
    /** Reads never create gravity data, so entities that never had gravity changed stay attachment-free and read as defaults. */
    private static Optional<GravityComponent> maybeGet(Entity entity) {
        return entity.hasData(GravityAttachments.GRAVITY) ? Optional.of(entity.getData(GravityAttachments.GRAVITY)) : Optional.empty();
    }

    private static Optional<GravityComponent> getOrCreate(Entity entity) {
        return Optional.of(entity.getData(GravityAttachments.GRAVITY));
    }

    /**
     * Returns the applied gravity direction for the given player
     * This is the direction that directly affects everything this mod changes
     * If the player is riding a vehicle this will be the applied gravity direction of the vehicle
     * Otherwise it will be the main gravity gravity direction of the player itself
     */
    public static Direction getGravityDirection(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getGravityDirection).orElse(Direction.DOWN);
        }
        return Direction.DOWN;
    }

    /**
     * Returns the true pull on the entity as a unit world-space vector, which may be off-axis.
     * getGravityDirection is this vector snapped to the nearest axis, and is what hitboxes, collision and the camera use.
     */
    public static Vec3 getGravityVector(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getGravityVector).orElse(new Vec3(0, -1, 0));
        }
        return new Vec3(0, -1, 0);
    }

    /**
     * The frame the camera, look direction, model and walking input use. Under off-axis gravity this is the snapped
     * axis while the entity is on the ground, and getGravityVector while it is airborne.
     */
    public static Vec3 getViewGravityVector(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getViewGravityVector).orElse(new Vec3(0, -1, 0));
        }
        return new Vec3(0, -1, 0);
    }

    public static List<Gravity> getGravityList(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity)
                    .map(GravityComponent::getGravity)
                    .orElse(new ArrayList<>());
        }
        return new ArrayList<>();
    }

    public static Direction getPrevGravtityDirection(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getPrevGravityDirection).orElse(Direction.DOWN);
        }
        return Direction.DOWN;
    }

    /**
     * Returns the main gravity direction for the given player
     * This may not be the applied gravity direction for the player, see GravityChangerAPI#getAppliedGravityDirection
     */
    public static Direction getDefaultGravityDirection(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getDefaultGravityDirection).orElse(Direction.DOWN);
        }
        return Direction.DOWN;
    }

    public static double getDefaultGravityStrength(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getDefaultGravityStrength).orElse(GravityChangerConfig.worldDefaultGravityStrength);
        }
        return 1;
    }



    public static double getGravityStrength(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getGravityStrength)
                    .orElseGet(() -> GravityChangerConfig.worldDefaultGravityStrength * getDimensionGravityStrength(entity.level()));
        }
        return 1d;
    }

    public static double getDimensionGravityStrength(Level level) {
        return level.hasData(GravityAttachments.DIMENSION_STRENGTH) ? level.getData(GravityAttachments.DIMENSION_STRENGTH).getDimensionGravityStrength() : 1d;
    }

    public static Direction getActualGravityDirection(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getActualGravityDirection).orElse(Direction.DOWN);
        }
        return Direction.DOWN;
    }

    public static boolean getIsInverted(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getInvertGravity).orElse(false);
        }
        return false;
    }

    public static Optional<RotationAnimation> getGravityAnimation(Entity entity) {
        if (EntityTags.canChangeGravity(entity)) {
            return maybeGet(entity).map(GravityComponent::getGravityAnimation);
        }
        return Optional.empty();
    }

    /**
     * Sets the main gravity direction for the given player
     * If the player is a ServerPlayerEntity and gravity direction changed also syncs the direction to the clients
     * If the player is either a ServerPlayerEntity or a LocalPlayer also slightly adjusts player position
     * This may not immediately change the applied gravity direction for the player, see GravityChangerAPI#getAppliedGravityDirection
     */
    public static void addGravity(Entity entity, Gravity gravity) {
        if(onCorrectSide(entity, true)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.addGravity(gravity, false);
                    GravityPacketSender.sendToClientsTrackingAndSelf(entity, new UpdateGravityPacket(entity.getId(), gravity, false));
                });
            }
        }
    }

    public static void addGravityClient(Player entity, Gravity gravity, ResourceLocation verifier, FriendlyByteBuf verifierInfo) {
        if(onCorrectSide(entity, false)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.addGravity(gravity, false);
                    sendVerified(new UpdateGravityPacket(gravity, false), verifier, verifierInfo);
                });
            }
        }
    }

    /**
    * Update gravity should always be automatically called when you call any api function
    * that could result in a gravityDirection change.
    * */
    public static void updateGravity(Entity entity) {
        updateGravity(entity, new RotationParameters());
    }

    public static void updateGravity(Entity entity, RotationParameters rotationParameters) {
        if (EntityTags.canChangeGravity(entity)) {
            maybeGet(entity).ifPresent(gc -> gc.updateGravity(rotationParameters,false));
        }
    }

    public static void setGravity(Entity entity, ArrayList<Gravity> gravity) {
        if(onCorrectSide(entity, true)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.setGravity(gravity, false);
                    GravityPacketSender.sendToClientsTrackingAndSelf(entity, new OverwriteGravityPacket(entity.getId(), gravity, false));
                });
            }
        }
    }
    public static void setGravityClient(Player entity, ArrayList<Gravity> gravity, ResourceLocation verifier, FriendlyByteBuf verifierInfo) {
        if(onCorrectSide(entity, false)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.setGravity(gravity, false);
                    sendVerified(new OverwriteGravityPacket(gravity, false), verifier, verifierInfo);
                });
            }
        }
    }

    public static void setIsInverted(Entity entity, boolean isInverted){
        setIsInverted(entity, isInverted, new RotationParameters());
    }

    public static void setIsInverted(Entity entity, boolean isInverted, RotationParameters rotationParameters) {
        if(onCorrectSide(entity, true)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.invertGravity(isInverted, rotationParameters, false);
                    GravityPacketSender.sendToClientsTrackingAndSelf(entity, new InvertGravityPacket(entity.getId(), isInverted, rotationParameters, false));
                });
            }
        }
    }

    public static void setDefualtGravityStrength(Entity entity, double strength) {
        if(onCorrectSide(entity, true)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.setDefaultGravityStrength(strength);
                    GravityPacketSender.sendToClientsTrackingAndSelf(entity, new DefaultGravityStrengthPacket(entity.getId(), strength));
                });
            }
        }
    }

    public static void setDimensionGravityStrength(Level level, double strength) {
        level.getData(GravityAttachments.DIMENSION_STRENGTH).setDimensionGravityStrength(strength);
    }

    public static void setIsInvertedClient(Player entity, boolean isInverted, RotationParameters rotationParameters, ResourceLocation verifier, FriendlyByteBuf verifierInfo) {
        if(onCorrectSide(entity, false)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.invertGravity(isInverted, rotationParameters, false);
                    sendVerified(new InvertGravityPacket(isInverted, rotationParameters, false), verifier, verifierInfo);
                });
            }
        }
    }

    public static void clearGravity(Entity entity){
        clearGravity(entity, new RotationParameters());
    }

    public static void clearGravity(Entity entity, RotationParameters rotationParameters) {
        if(onCorrectSide(entity, true)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.clearGravity(rotationParameters, false);
                    GravityPacketSender.sendToClientsTrackingAndSelf(entity, new OverwriteGravityPacket(entity.getId(),  new ArrayList<>(), false));
                });
            }
        }
    }
    public static void clearGravityClient(Player entity, RotationParameters rotationParameters, ResourceLocation verifier, FriendlyByteBuf verifierInfo) {
        if(onCorrectSide(entity, false)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.clearGravity(rotationParameters, false);
                    sendVerified(new OverwriteGravityPacket(new ArrayList<>(), false), verifier, verifierInfo);
                });
            }
        }
    }

    @Deprecated
    public static void setDefaultGravityDirection(Entity entity, Direction gravityDirection, int animationDurationMs) {
        setDefaultGravityDirection(entity, gravityDirection, new RotationParameters().rotationTime(animationDurationMs));
    }

    public static void setDefaultGravityDirection(Entity entity, Direction gravityDirection) {
        setDefaultGravityDirection(entity, gravityDirection, new RotationParameters());
    }

    public static void setDefaultGravityDirection(Entity entity, Direction gravityDirection, RotationParameters rotationParameters) {
        if(onCorrectSide(entity, true)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.setDefaultGravityDirection(gravityDirection, rotationParameters, false);
                    GravityPacketSender.sendToClientsTrackingAndSelf(entity, new DefaultGravityPacket(entity.getId(), gravityDirection, rotationParameters, false));
                });
            }
        }
    }
    public static void setDefaultGravityDirectionClient(Player entity, Direction gravityDirection, RotationParameters rotationParameters, ResourceLocation verifier, FriendlyByteBuf verifierInfo) {
        if(onCorrectSide(entity, false)) {
            if (EntityTags.canChangeGravity(entity)) {
                getOrCreate(entity).ifPresent(gc -> {
                    gc.setDefaultGravityDirection(gravityDirection, rotationParameters, false);
                    sendVerified(new DefaultGravityPacket(gravityDirection, rotationParameters, false), verifier, verifierInfo);
                });
            }
        }
    }

    /**
     * For internal use only, direct calls on GravityComponent will cause de-sync between client and server.
     */
    @Nullable
    public static GravityComponent getGravityComponent(Entity entity){
        return getOrCreate(entity).orElse(null);
    }
    
    /**
     * Returns the world relative velocity for the given player
     * Using minecraft's methods to get the velocity of a the player will return player relative velocity
     */
    public static Vec3 getWorldVelocity(Entity playerEntity) {
        return RotationUtil.vecPlayerToWorld(playerEntity.getDeltaMovement(), getGravityDirection(playerEntity));
    }

    /**
     * Sets the world relative velocity for the given player
     * Using minecraft's methods to set the velocity of an entity will set player relative velocity
     */
    public static void setWorldVelocity(Entity entity, Vec3 worldVelocity) {
        entity.setDeltaMovement(RotationUtil.vecWorldToPlayer(worldVelocity, getGravityDirection(entity)));
    }

    /**
     * Returns eye position offset from feet position for the given entity
     */
    public static Vec3 getEyeOffset(Entity entity) {
        return RotationUtil.vecPlayerToWorld(0, (double) entity.getEyeHeight(), 0, getGravityDirection(entity));
    }

    private static <P extends GravityPacket & CustomPacketPayload> void sendVerified(P packet, ResourceLocation verifier, FriendlyByteBuf verifierInfo) {
        packet.verifier = verifier;
        packet.verifierInfo = new byte[verifierInfo.readableBytes()];
        verifierInfo.getBytes(verifierInfo.readerIndex(), packet.verifierInfo);
        GravityPacketSender.sendToServer(packet);
    }

    private static boolean onCorrectSide(Entity entity, boolean shouldBeOnServer) {
        if (entity.level().isClientSide() && shouldBeOnServer) {
            GravityChangerMod.LOGGER.error("GravityChangerAPI function cannot be called from the server, use dedicated client server. ", new Exception());
            return false;
        }
        if (!entity.level().isClientSide() && !shouldBeOnServer) {
            GravityChangerMod.LOGGER.error("GravityChangerAPI function cannot be called from the client, use dedicated client client. ", new Exception());
            return false;
        }
        return true;
    }
}
