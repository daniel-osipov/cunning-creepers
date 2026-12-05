package dev.danielosipov.cunningcreepers;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(CunningCreepers.MODID)
public final class CunningCreepers {
    public static final String MODID = "cunningcreepers";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CunningCreepers(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, CcConfig.SPEC);
        CreeperHooks.register();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
