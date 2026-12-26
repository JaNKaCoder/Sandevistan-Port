package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.smi7i.sandevistan.client.mech.MechFx;
import com.smi7i.sandevistan.client.mech.MechPushClient;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.client.mech.MechSingularityClient;
import com.smi7i.sandevistan.client.mech.SkyShatterClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

public final class SandevistanWorldPass {
   static final List<EntityRenderState> PENDING = new ArrayList<>();
   private static final RenderType FULLSCREEN_MULTIPLY = fullscreenType("fullscreen_multiply_2x", SandevistanHud.MULTIPLY_2X);
   private static final RenderType FULLSCREEN_ADD = fullscreenType("fullscreen_add", BlendFunction.ADDITIVE);

   private SandevistanWorldPass() {
   }

   private static RenderType fullscreenType(String name, BlendFunction blend) {
      RenderPipeline pipeline = RenderPipelines.register(
         RenderPipeline.builder(new Snippet[]{RenderPipelines.GUI_SNIPPET})
            .withLocation(ResourceLocation.fromNamespaceAndPath("sandevistan", "pipeline/" + name))
            .withColorTargetState(new ColorTargetState(blend))
            .withCull(false)
            .build()
      );
      return RenderType.create("sandevistan_" + name, RenderSetup.builder(pipeline).createRenderSetup());
   }

   public static void render(Minecraft mc, CameraRenderState camera, DeltaTracker deltaTracker, FeatureRenderDispatcher features, SubmitNodeStorage storage) {
      float partial = deltaTracker.getGameTimeDeltaPartialTick(true);
      float t = ClientSandevistanState.tintForFrame(partial);
      float red = ClientSandevistanState.overheatForFrame(partial);
      boolean filter = ClientSandevistanState.anyFilter(partial) && !IrisCompat.shadersActive();
      boolean holograms = Holo3D.hasAny() && !IrisCompat.shadersActive();
      boolean bursts = HitBurst.hasAny() && !IrisCompat.shadersActive();
      boolean mantisFx = MantisBladesFx.hasAny() && !IrisCompat.shadersActive();
      boolean gorillaFx = GorillaArmsFx.hasAny() && !IrisCompat.shadersActive();
      boolean monowireFx = MonowireFx.hasAny() && !IrisCompat.shadersActive();
      boolean cyberdeckFx = CyberdeckFx.hasAny() && !IrisCompat.shadersActive();
      boolean capriHolo = CapriHoloRenderer.hasAny() && !IrisCompat.shadersActive();
      boolean mechFx = MechFx.hasAny() && !IrisCompat.shadersActive();
      boolean stage = MechShowdownClient.hasStage() && !IrisCompat.shadersActive();
      boolean sing = MechSingularityClient.hasAny() && !IrisCompat.shadersActive();
      boolean sky = SkyShatterClient.hasAny() && !IrisCompat.shadersActive();
      boolean push = MechPushClient.hasAny() && !IrisCompat.shadersActive();
      if (filter
         || !PENDING.isEmpty()
         || holograms
         || bursts
         || mantisFx
         || gorillaFx
         || monowireFx
         || cyberdeckFx
         || capriHolo
         || mechFx
         || stage
         || sing
         || sky
         || push) {
         if (sing || push) {
            MechSingularityClient.lensPass(mc, camera, partial);
         }

         Matrix4fStack modelView = RenderSystem.getModelViewStack();
         modelView.pushMatrix().mul(camera.viewRotationMatrix);

         try {
            if (filter) {
               PoseStack screen = new PoseStack();
               screen.mulPose(new Matrix4f(camera.viewRotationMatrix).invert());
               int multiply = SandevistanHud.multiplyColor(t, red);
               int glow = SandevistanHud.glowColor(t);
               storage.submitCustomGeometry(screen, FULLSCREEN_MULTIPLY, (pose, buffer) -> quad(pose, buffer, multiply));
               if ((glow & 16777215) != 0) {
                  storage.submitCustomGeometry(screen, FULLSCREEN_ADD, (pose, buffer) -> quad(pose, buffer, glow));
               }

               features.renderAllFeatures(storage);
            }

            if (!PENDING.isEmpty()) {
               EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
               Vec3 cam = camera.pos;
               PoseStack poseStack = new PoseStack();

               for (EntityRenderState state : PENDING) {
                  dispatcher.submit(state, camera, state.x - cam.x(), state.y - cam.y(), state.z - cam.z(), poseStack, storage);
               }

               features.renderAllFeatures(storage);
            }

            if (stage) {
               MechShowdownClient.submitStage(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (mechFx) {
               MechFx.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (push) {
               MechPushClient.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (sky) {
               SkyShatterClient.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (sing) {
               MechSingularityClient.submitDark(storage, camera, partial);
               features.renderAllFeatures(storage);
               MechSingularityClient.submitGlow(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (bursts) {
               HitBurst.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (mantisFx) {
               MantisBladesFx.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (gorillaFx) {
               GorillaArmsFx.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (monowireFx) {
               MonowireFx.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (cyberdeckFx) {
               CyberdeckFx.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (capriHolo) {
               CapriHoloRenderer.submit(storage, camera, partial);
               features.renderAllFeatures(storage);
            }

            if (holograms) {
               Holo3D.submit(new PoseStack(), storage, camera, partial);
               features.renderAllFeatures(storage);
            }
         } finally {
            modelView.popMatrix();
            PENDING.clear();
         }
      }
   }

   private static void quad(Pose pose, VertexConsumer buffer, int color) {
      float s = 50.0F;
      float z = -1.0F;
      buffer.addVertex(pose, -s, -s, z).setColor(color);
      buffer.addVertex(pose, s, -s, z).setColor(color);
      buffer.addVertex(pose, s, s, z).setColor(color);
      buffer.addVertex(pose, -s, s, z).setColor(color);
   }
}
