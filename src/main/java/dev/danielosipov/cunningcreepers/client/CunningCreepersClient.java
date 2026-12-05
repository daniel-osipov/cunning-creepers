package dev.danielosipov.cunningcreepers.client;

import dev.danielosipov.cunningcreepers.CunningCreepers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only: NeoForge's built-in config screen (Mods menu → Config). Not loaded on dedicated servers. */
@Mod(value = CunningCreepers.MODID, dist = Dist.CLIENT)
public final class CunningCreepersClient {
    public CunningCreepersClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
