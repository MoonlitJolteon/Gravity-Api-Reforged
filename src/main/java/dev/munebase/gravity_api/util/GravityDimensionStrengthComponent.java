package dev.munebase.gravity_api.util;

import dev.munebase.gravity_api.util.packet.DimensionStrengthPacket;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

public class GravityDimensionStrengthComponent implements GravityDimensionStrengthInterface {
    double gravityStrength = 1;
    private final Level currentLevel;

    public GravityDimensionStrengthComponent(Level level) {
        this.currentLevel = level;
    }

    @Override
    public double getDimensionGravityStrength() {
        return gravityStrength;
    }

    @Override
    public void setDimensionGravityStrength(double strength) {
        if (currentLevel instanceof ServerLevel serverLevel) {
            gravityStrength = strength;
            PacketDistributor.sendToPlayersInDimension(serverLevel, new DimensionStrengthPacket(strength));
        }
    }

    /** Client side: apply the strength the server sent. */
    public void receiveSync(double strength) {
        gravityStrength = strength;
    }

    /** Sends this dimension's strength to a player who just joined or entered it. */
    public void syncTo(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new DimensionStrengthPacket(gravityStrength));
    }

    public void readFromNbt(CompoundTag tag, HolderLookup.Provider registries) {
        gravityStrength = tag.getDouble("DimensionGravityStrength");
    }

    public void writeToNbt(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putDouble("DimensionGravityStrength", gravityStrength);
    }
}
