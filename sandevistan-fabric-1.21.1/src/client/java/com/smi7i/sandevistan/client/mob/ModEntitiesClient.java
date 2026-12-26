package com.smi7i.sandevistan.client.mob;

/**
 * 1.21.1 entity renderer registration bridge.
 *
 * <p>The original 26.2 extract-style mob renderers cannot run on 1.21.1. This port registers its
 * native humanoid/no-op renderers centrally in ClientRenderers using the original entity textures,
 * so this legacy initializer intentionally adds no duplicate registrations.</p>
 */
public final class ModEntitiesClient {
   private ModEntitiesClient() {
   }

   public static void init() {
   }
}