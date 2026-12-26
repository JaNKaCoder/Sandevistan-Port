package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.smi7i.sandevistan.Sandevistan;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.Minecraft;

/** Client-only resource wiring that replaced the 26.2 resource reload hooks. */
final class ClientResources {
    private ClientResources() {
    }

    static void init() {
        // Some of the arm/mech models are loaded directly by renderers rather than only by item definitions.
        ModelLoadingPlugin.register(ctx -> Minecraft.getInstance().getResourceManager()
                .listResources("models", id -> id.getNamespace().equals(Sandevistan.MOD_ID))
                .keySet().forEach(id -> ctx.addModels(Sandevistan.id(
                        id.getPath().substring("models/".length(), id.getPath().length() - ".json".length())))));
        CoreShaderRegistrationCallback.EVENT.register(ctx -> ctx.register(Sandevistan.id("lens"),
                DefaultVertexFormat.POSITION, shader -> {
                    com.smi7i.sandevistan.client.mech.SingularityLens.setShader(shader);
                    Sandevistan.LOGGER.info("Sandevistan: lens shader loaded");
                }));
    }
}
