package dev.munebase.gravity_api.mixin;


import org.spongepowered.asm.mixin.Shadow;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(AbstractArrow.class)
public abstract class PersistentProjectileEntityMixin extends Entity {

    @Shadow public abstract boolean isNoPhysics();

    public PersistentProjectileEntityMixin(EntityType<?> type, Level world) {
        super(type, world);
    }


    @ModifyVariable(
            method = "tick",
            at = @At(
                    value = "STORE"
            )
            ,ordinal = 0
    )
    public Vec3 tick(Vec3 modify){
        if (this.isNoPhysics()) return modify; // vanilla skips applyGravity then
        double gravity = this.getGravity(); // what applyGravity subtracts: scaled by strength, 0 with NoGravity
        modify = new Vec3(modify.x, modify.y+gravity, modify.z);
        modify = RotationUtil.vecWorldToPlayer(modify,GravityChangerAPI.getGravityDirection(this));
        modify = new Vec3(modify.x, modify.y-gravity, modify.z);
        modify = RotationUtil.vecPlayerToWorld(modify,GravityChangerAPI.getGravityDirection(this));
        return  modify;
    }


    @ModifyArgs(
            method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;<init>(Lnet/minecraft/world/entity/EntityType;DDDLnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
                    ordinal = 0
            )
    )
    private static void modifyargs_init_init_0(Args args, EntityType<? extends AbstractArrow> type, LivingEntity owner, Level world, ItemStack pickupItem, ItemStack firedFromWeapon) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(owner);
        if(gravityDirection == Direction.DOWN) return;

        Vec3 pos = owner.getEyePosition().subtract(RotationUtil.vecPlayerToWorld(0.0D, 0.10000000149011612D, 0.0D, gravityDirection));
        args.set(1, pos.x);
        args.set(2, pos.y);
        args.set(3, pos.z);
    }

}
