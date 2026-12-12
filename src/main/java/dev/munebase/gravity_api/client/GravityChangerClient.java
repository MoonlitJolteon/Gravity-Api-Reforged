package dev.munebase.gravity_api.client;

import dev.munebase.gravity_api.GravityChangerMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only setup: the in-game config screen (Mods > Gravity API > Config). */
@Mod(value = GravityChangerMod.MOD_ID, dist = Dist.CLIENT)
public class GravityChangerClient {
    public GravityChangerClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
