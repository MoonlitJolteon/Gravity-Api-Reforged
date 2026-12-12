package com.fusionflux.gravity_api.mixin;

import com.fusionflux.gravity_api.api.GravityChangerAPI;
import com.fusionflux.gravity_api.util.RotationUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mobs (piglins, pillagers) aim crossbows at a target's body, a third of its height up. Under changed gravity
 * "up" is the target's gravity-relative up. Before 1.21 this lived in Piglin/Pillager#shoot.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {
    private static Vec3 gravity_api$aimPoint(LivingEntity target, Direction gravityDirection) {
        return target.position().add(RotationUtil.vecPlayerToWorld(0.0D, target.getBbHeight() * 0.3333333333333333D, 0.0D, gravityDirection));
    }

    @WrapOperation(method = "shootProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getX()D", ordinal = 0))
    private double gravity_api$targetX(LivingEntity target, Operation<Double> original) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(target);
        return gravityDirection == Direction.DOWN ? original.call(target) : gravity_api$aimPoint(target, gravityDirection).x;
    }

    @WrapOperation(method = "shootProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getY(D)D", ordinal = 0))
    private double gravity_api$targetY(LivingEntity target, double scale, Operation<Double> original) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(target);
        return gravityDirection == Direction.DOWN ? original.call(target, scale) : gravity_api$aimPoint(target, gravityDirection).y;
    }

    @WrapOperation(method = "shootProjectile", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getZ()D", ordinal = 0))
    private double gravity_api$targetZ(LivingEntity target, Operation<Double> original) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(target);
        return gravityDirection == Direction.DOWN ? original.call(target) : gravity_api$aimPoint(target, gravityDirection).z;
    }

    // Same flatter arc the 1.20.1 piglin/pillager mixins used when the target's gravity is changed.
    @WrapOperation(method = "shootProjectile", at = @At(value = "INVOKE", target = "Ljava/lang/Math;sqrt(D)D"))
    private double gravity_api$arc(double value, Operation<Double> original, LivingEntity shooter, Projectile projectile, int index, float velocity, float inaccuracy, float angle, LivingEntity target) {
        double distance = original.call(value);
        return GravityChangerAPI.getGravityDirection(target) == Direction.DOWN ? distance : Math.sqrt(distance);
    }
}
