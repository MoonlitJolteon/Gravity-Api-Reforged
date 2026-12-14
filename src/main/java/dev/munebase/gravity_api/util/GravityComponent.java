package dev.munebase.gravity_api.util;

import dev.munebase.gravity_api.RotationAnimation;
import dev.munebase.gravity_api.api.RotationParameters;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

public interface GravityComponent {
    void tick();

    void readFromNbt(CompoundTag tag, HolderLookup.Provider registries);

    void writeToNbt(CompoundTag tag, HolderLookup.Provider registries);

    //Internal

    @ApiStatus.Internal
    void onGravityChanged(Direction oldGravity, Direction newGravity, RotationParameters rotationParameters, boolean initialGravity);

    @ApiStatus.Internal
    void updateGravity(RotationParameters rotationParameters, boolean initialGravity);

    //Get

    Direction getGravityDirection();

    Direction getPrevGravityDirection();

    Direction getDefaultGravityDirection();

    double getGravityStrength();
    void setDefaultGravityStrength(double strength);

    double getDefaultGravityStrength();
    Direction getActualGravityDirection();

    /** Applied unit world-space pull, possibly off-axis. getGravityDirection is this snapped to an axis for collision. */
    Vec3 getGravityVector();

    /** The frame the view, look direction, model and walking input use: getGravityVector while airborne, the snapped axis on the ground. */
    Vec3 getViewGravityVector();

    List<Gravity> getGravity();

    boolean getInvertGravity();

    RotationAnimation getGravityAnimation();

    //Set

    void setGravity(List<Gravity> gravityList, boolean initialGravity);

    void invertGravity(boolean isInverted, RotationParameters rotationParameters, boolean initialGravity);

    void setDefaultGravityDirection(Direction gravityDirection, RotationParameters rotationParameters, boolean initialGravity);

    void addGravity(Gravity gravity, boolean initialGravity);

    void clearGravity(RotationParameters rotationParameters, boolean initialGravity);
}
