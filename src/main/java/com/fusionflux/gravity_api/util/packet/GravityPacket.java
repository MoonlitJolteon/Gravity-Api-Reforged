package com.fusionflux.gravity_api.util.packet;

import com.fusionflux.gravity_api.api.RotationParameters;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public abstract class GravityPacket {
    public int entityId = -1;

    /** Client-sent packets name a registered verifier and the info it needs; the server asks it before applying. */
    @Nullable
    public ResourceLocation verifier;
    public byte[] verifierInfo = new byte[0];

    public abstract RotationParameters getRotationParameters();

    /** Server side: may this client-sent packet be applied? Packet types with no verifier registry never are. */
    public boolean verify(ServerPlayer player) {
        return false;
    }
}
