package com.fusionflux.gravity_api.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.item.ExperienceBottleItem;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExperienceBottleItem.class)
public abstract class ExperienceBottleItemMixin extends Item {

    public ExperienceBottleItemMixin(Properties settings) {
        super(settings);
    }

    @WrapOperation(
            method = "use",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/ThrownExperienceBottle;shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFF)V"
            )
    )
    public void wrapOperation_use_setProperties(ThrownExperienceBottle target, Entity user, float pitch, float yaw, float roll, float modifierZ, float modifierXYZ, Operation<Void> original) {
        original.call(target, user, pitch, yaw, 0.0F, modifierZ, modifierXYZ);
    }

}



