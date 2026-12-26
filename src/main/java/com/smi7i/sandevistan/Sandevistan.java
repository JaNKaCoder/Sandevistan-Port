package com.smi7i.sandevistan;

import com.smi7i.sandevistan.mob.ModEntities;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Sandevistan implements ModInitializer {
    public static final String MOD_ID = "sandevistan";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    /** 1.21.1 dust particles take a normalized RGB vector rather than a packed int. */
    public static Vector3f rgb(int color) {
        return new Vector3f(
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F);
    }

    @Override
    public void onInitialize() {
        LOGGER.info("Sandevistan: common init");
        ModDataComponents.init();
        ModEntities.init();
        ModItems.init();
        ModBlocks.init();
        ModSounds.init();
    }
}
