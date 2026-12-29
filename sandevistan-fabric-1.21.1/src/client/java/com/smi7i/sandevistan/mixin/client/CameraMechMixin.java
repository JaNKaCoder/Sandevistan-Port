package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.client.PsychosisDeathClient;
import com.smi7i.sandevistan.client.PsychosisSoul;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechPoses;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.client.mech.MechSingularityClient;
import com.smi7i.sandevistan.mech.MechManager;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 port of the original {@code CameraMixin}: binding cutscene / boarding / singularity-risen
 * cameras. 1.21.1 computes the whole camera inside {@code Camera.setup}, so the override is applied
 * at its TAIL (FOV is handled by {@code GameRendererMechMixin.getFov}).
 */
@Mixin(Camera.class)
public abstract class CameraMechMixin {
    @Shadow
    private Entity entity;
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    protected abstract void move(float forwards, float up, float left);

    @Inject(method = "setup", at = @At("TAIL"))
    private void sandevistan$camera(BlockGetter level, Entity cameraEntity, boolean detachedCamera, boolean mirror,
                                    float partialTicks, CallbackInfo ci) {
        double[] cut = MechCutscene.camera(partialTicks);
        if (cut == null) {
            cut = MechShowdownClient.cutsceneCamera(partialTicks);
        }
        if (cut == null) {
            cut = MechShowdownClient.runCamera(partialTicks);
        }
        if (cut == null) {
            cut = PsychosisDeathClient.camera(partialTicks);
        }
        if (cut == null) {
            cut = MechSingularityClient.riseCamera(Minecraft.getInstance(), partialTicks);
        }
        if (cut != null) {
            this.setRotation((float)cut[3], (float)cut[4]);
            this.setPosition(new Vec3(cut[0], cut[1], cut[2]));
            return;
        }
        if (!this.detached && this.entity instanceof Player player && MechManager.isEquipping(player)) {
            long start = player.getAttachedOrElse(ModAttachments.MECH_EQUIP_START, 0L);
            float t = ((float)(player.level().getGameTime() - start) + partialTicks) / 20.0F;
            float k = MechPoses.climb(t);
            float hop = MechPoses.climbHop(k) / 16.0F * 0.9375F;
            this.setPosition(((Camera)(Object)this).getPosition().add(0.0, -(1.0F - k) * 0.7F + hop, 0.0));
        }
        if (PsychosisSoul.active() && this.entity == PsychosisSoul.soul()) {
            float yaw = PsychosisSoul.yaw();
            float pitch = PsychosisSoul.pitch();
            CameraType type = Minecraft.getInstance().options.getCameraType();
            if (this.detached && type.isMirrored()) {
                yaw += 180.0F;
                pitch = -pitch;
            }
            this.setRotation(yaw, pitch);
            this.setPosition(PsychosisSoul.eyePosition(partialTicks));
            if (this.detached) {
                this.move(-4.0F, 0.0F, 0.0F);
            }
        }
    }
}
