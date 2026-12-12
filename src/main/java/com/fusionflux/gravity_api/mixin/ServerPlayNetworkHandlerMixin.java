package com.fusionflux.gravity_api.mixin;


import com.fusionflux.gravity_api.api.GravityChangerAPI;
import com.fusionflux.gravity_api.util.RotationUtil;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerPlayNetworkHandlerMixin {
    private static double gravitychanger$onPlayerMove_playerMovementY;

    @Shadow public ServerPlayer player;

    @Shadow private static double clampHorizontal(double d) { return 0; };

    @Shadow private static double clampVertical(double d) { return 0; };

    @Shadow private double lastGoodX;

    @Shadow private double lastGoodY;

    @Shadow private double lastGoodZ;

    @Redirect(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;getY()D",
                    ordinal = 3
            )
    )
    private double redirect_onPlayerMove_getY_3(ServerPlayer serverPlayerEntity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(serverPlayerEntity);
        if(gravityDirection == Direction.DOWN) {
            return serverPlayerEntity.getY();
        }

        return RotationUtil.vecWorldToPlayer(serverPlayerEntity.position(), gravityDirection).y;
    }

    @Redirect(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    // 1.21 inserted setKnownMovement's getX/Y/Z (#7) before the second fall-damage check, which is now #8
                    target = "Lnet/minecraft/server/level/ServerPlayer;getY()D",
                    ordinal = 8
            )
    )
    private double redirect_onPlayerMove_getY_7(ServerPlayer serverPlayerEntity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(serverPlayerEntity);
        if(gravityDirection == Direction.DOWN) {
            return serverPlayerEntity.getY();
        }

        return RotationUtil.vecWorldToPlayer(serverPlayerEntity.position(), gravityDirection).y;
    }

    @ModifyVariable(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;onGround()Z",
                    ordinal = 0
            ),
            ordinal = 0
    )
    private boolean modify_onPlayerMove_boolean_0(boolean value, ServerboundMovePlayerPacket packet) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.player);
        if(gravityDirection == Direction.DOWN) {
            return value;
        }

        gravitychanger$onPlayerMove_playerMovementY = RotationUtil.vecWorldToPlayer(
                clampHorizontal(packet.getX(this.player.getX())) - this.lastGoodX,
                clampVertical(packet.getY(this.player.getY())) - this.lastGoodY,
                clampHorizontal(packet.getZ(this.player.getZ())) - this.lastGoodZ,
                gravityDirection
        ).y;
        return gravitychanger$onPlayerMove_playerMovementY > 0.0D;
    }

    @ModifyVariable(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;getX()D",
                    ordinal = 5
            ),
            ordinal = 10
    )
    private double modify_onPlayerMove_double_12(double value) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.player);
        if(gravityDirection == Direction.DOWN) {
            return value;
        }

        return gravitychanger$onPlayerMove_playerMovementY;
    }

    @ModifyArg(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
                    ordinal = 0
            ),
            index = 1
    )
    private Vec3 modify_onPlayerMove_move_0(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.player);
        if(gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.vecWorldToPlayer(vec3d, gravityDirection);
    }

    //@Redirect(
    //        method = "handleMoveVehicle",
    //        at = @At(
    //                value = "INVOKE",
    //                target = "Lnet/minecraft/world/entity/Entity;getY()D",
    //                ordinal = 0
    //        )
    //)
    //private double redirect_onVehicleMove_getY_0(Entity instance) {
    //    Direction gravityDirection = ((EntityAccessor) instance).gravitychanger$getAppliedGravityDirection();
    //    if(gravityDirection == Direction.DOWN) {
    //        return instance.getY();
    //    }
//
    //    return RotationUtil.vecWorldToPlayer(instance.getPos(), gravityDirection).y;
    //}
//
    //@Redirect(
    //        method = "handleMoveVehicle",
    //        at = @At(
    //                value = "INVOKE",
    //                target = "Lnet/minecraft/world/entity/Entity;getY()D",
    //                ordinal = 2
    //        )
    //)
    //private double redirect_onVehicleMove_getY_2(Entity instance) {
    //    Direction gravityDirection = ((EntityAccessor) instance).gravitychanger$getAppliedGravityDirection();
    //    if(gravityDirection == Direction.DOWN) {
    //        return instance.getY();
    //    }
//
    //    return RotationUtil.vecWorldToPlayer(instance.getPos(), gravityDirection).y;
    //}

    @ModifyArg(
            method = "handleMoveVehicle",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
            ),
            index = 1
    )
    private Vec3 modify_onVehicleMove_move_0(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.player);
        if(gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.vecWorldToPlayer(vec3d, gravityDirection);
    }

    //@ModifyVariable(
    //        method = "handleMoveVehicle",
    //        at = @At(
    //                value = "INVOKE",
    //                target = "Lnet/minecraft/world/entity/Entity;getX()D",
    //                ordinal = 1
    //        ),ordinal = 0
    //)
    //private double modify_onVehicleMove_double_12(double value) {
    //    Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.player);
    //    if(gravityDirection == Direction.DOWN) {
    //        return value;
    //    }
//
    //    return gravitychanger$onPlayerMove_playerMovementY;
    //}


    @ModifyArgs(
            method = "noBlocksAround",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/AABB;expandTowards(DDD)Lnet/minecraft/world/phys/AABB;"
            )
    )
    private void modify_onVehicleMove_move_0(Args args) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.player);
        Vec3 argVec = new Vec3(args.get(0),args.get(1),args.get(2));
        argVec = RotationUtil.vecWorldToPlayer(argVec, gravityDirection);

        args.set(0,argVec.x);
        args.set(1,argVec.y);
        args.set(2,argVec.z);

    }
    @ModifyArgs(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;doCheckFallDamage(DDDZ)V",
                    ordinal = 0
            )
    )
    private void modify_onPlayerMove_handleFall_0(Args args) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.player);
        Vec3 argVec = new Vec3(args.get(0), args.get(1), args.get(2));
        argVec = RotationUtil.vecWorldToPlayer(argVec, gravityDirection);
        args.set(0,argVec.x);
        args.set(1,argVec.y);
        args.set(2,argVec.z);

    }

    double testvaluey =0;
    @Inject(
            method = "handleMovePlayer",
            at = @At(
                    value = "HEAD"
            )
    )
    private void test(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        testvaluey = this.player.getY();
    }
    @ModifyArgs(
            method = "handleMovePlayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;doCheckFallDamage(DDDZ)V",
                    ordinal = 1
            )
    )
    private void modify_onPlayerMove_handleFall_1(Args args) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.player);
        Vec3 argVec = new Vec3(args.get(0), this.player.getY()-testvaluey, args.get(2));
        argVec = RotationUtil.vecWorldToPlayer(argVec, gravityDirection);
        args.set(0,argVec.x);
        args.set(1,argVec.y);
        args.set(2,argVec.z);

    }
}
