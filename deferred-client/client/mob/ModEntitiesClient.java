package com.smi7i.sandevistan.client.mob;

import com.smi7i.sandevistan.mob.ModEntities;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class ModEntitiesClient {
   private ModEntitiesClient() {
   }

   public static void init() {
      EntityRendererRegistry.register(ModEntities.MAELSTROM_GANGER, MaelstromGangerRenderer::new);
      EntityRendererRegistry.register(ModEntities.ARASAKA_OPERATIVE, ArasakaOperativeRenderer::new);
      EntityRendererRegistry.register(ModEntities.CYBERPSYCHO, CyberpsychoRenderer::new);
      EntityRendererRegistry.register(ModEntities.RIPPERDOC_NPC, RipperdocNpcRenderer::new);
      EntityRendererRegistry.register(ModEntities.ARASAKA_BOLT, ArasakaBoltRenderer::new);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         CyberpsychoRenderer.clearTrails();
         ArasakaOperativeRenderer.clearTrails();
         MobPlsArmLayer.clearAnims();
      });
   }
}
