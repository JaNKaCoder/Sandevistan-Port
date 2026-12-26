package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.smi7i.sandevistan.ModBlocks;
import com.smi7i.sandevistan.Sandevistan;
import com.smi7i.sandevistan.mech.MechManager;
import com.smi7i.sandevistan.mob.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * Minimal 1.21.1 renderer registrations.
 *
 * <p>Every custom entity type must have a renderer on the client, otherwise the vanilla
 * {@code EntityRenderDispatcher} throws a NullPointerException as soon as the entity is visible.
 * The full custom mob/mech renderers are still part of the deferred client rendering port; these
 * fallbacks keep the world renderable and use the original entity textures for humanoids.</p>
 */
final class ClientRenderers {
    private ClientRenderers() {
    }

    static void init() {
        registerHumanoid(ModEntities.MAELSTROM_GANGER, "textures/entity/maelstrom_ganger_0.png", 0.55F);
        registerHumanoid(ModEntities.ARASAKA_OPERATIVE, "textures/entity/arasaka_agent.png", 0.55F);
        registerHumanoid(ModEntities.CYBERPSYCHO, "textures/entity/cyberpsycho.png", 0.65F);
        registerHumanoid(ModEntities.RIPPERDOC_NPC, "textures/entity/ripperdoc_npc.png", 0.5F);
        EntityRendererRegistry.register(ModEntities.ARASAKA_BOLT, NoopRenderer::new);
        EntityRendererRegistry.register(MechManager.MECH_SUIT, com.smi7i.sandevistan.client.mech.MechSuitRenderer::new);
        EntityRendererRegistry.register(com.smi7i.sandevistan.PlsServer.PLS_ROCKET, NoopRenderer::new);
        BlockEntityRendererRegistry.register(ModBlocks.ARASAKA_CASE_BE, ArasakaCaseRenderer::new);
    }

    private static <T extends Mob> void registerHumanoid(EntityType<? extends T> type, String texturePath, float shadow) {
        ResourceLocation texture = ResourceLocation.fromNamespaceAndPath(Sandevistan.MOD_ID, texturePath);
        EntityRendererRegistry.register(type, context -> new TextureMobRenderer<>(context, texture, shadow));
    }

    private static final class TextureMobRenderer<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;

        private TextureMobRenderer(EntityRendererProvider.Context context, ResourceLocation texture, float shadow) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), shadow);
            this.texture = texture;
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return this.texture;
        }
    }

    private static final class NoopRenderer<T extends Entity> extends EntityRenderer<T> {
        private static final ResourceLocation PLACEHOLDER =
                ResourceLocation.fromNamespaceAndPath(Sandevistan.MOD_ID, "textures/item/sandevistan.png");

        private NoopRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(T entity, float yaw, float partialTick, PoseStack poseStack,
                           MultiBufferSource bufferSource, int packedLight) {
            // Custom projectile/mech visuals are deferred; a registered no-op prevents a null renderer crash.
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return PLACEHOLDER;
        }
    }
}
