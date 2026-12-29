package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.client.PsychosisDeathClient;
import com.smi7i.sandevistan.client.SandevistanAfterimages;
import com.smi7i.sandevistan.client.mech.MechCutscene;
import com.smi7i.sandevistan.client.mech.MechPoses;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.21.1 port of the original {@code PlayerModelMechMixin}: hides the pilot's arms and legs while
 * the worn exoskeleton is active (the reference art shows only the torso/head inside the chest),
 * plus the glide, showdown-jitter, death-slump and boarding knock-out poses.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMechMixin {
    @org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private net.minecraft.client.model.geom.ModelPart cloak;

    @Inject(method = "setupAnim", at = @At("HEAD"))
    private void sandevistan$resetAndFreezeSwim(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                                float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        PlayerModel<?> self = (PlayerModel<?>)(Object)this;
        // HumanoidModel.setupAnim never resets head.zRot (and limb/body z/y rotations can survive
        // a one-off pose such as the cyberpsychosis collapse); clear them every frame.
        self.head.zRot = 0.0F;
        self.body.xRot = 0.0F;
        self.body.yRot = 0.0F;
        self.body.zRot = 0.0F;
        self.rightArm.zRot = 0.0F;
        self.leftArm.zRot = 0.0F;
        self.rightLeg.zRot = 0.0F;
        self.leftLeg.zRot = 0.0F;
        if (entity instanceof Player player && ModAttachments.hasMech(player)) {
            // No swim pose/animation while piloting the mech; keeps the body and suit upright in water.
            self.swimAmount = 0.0F;
        }
    }

    @Inject(method = "setupAnim", at = @At("TAIL"))
    private void sandevistan$mechPilot(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                       float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player player)) {
            return;
        }
        PlayerModel<?> self = (PlayerModel<?>)(Object)this;
        SandevistanAfterimages.GhostPlayer ghost = player instanceof SandevistanAfterimages.GhostPlayer g ? g : null;
        boolean inMech;
        float climb;
        if (ghost != null) {
            inMech = ghost.mechGhost != null;
            climb = ghost.mechGhost != null ? ghost.mechGhost.climb() : 1.0F;
        } else {
            inMech = ModAttachments.hasMech(player);
            climb = 1.0F;
            if (inMech) {
                long equipStart = player.getAttachedOrElse(ModAttachments.MECH_EQUIP_START, 0L);
                if (equipStart > 0L) {
                    float t = ((float)(player.level().getGameTime() - equipStart)
                            + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)) / 20.0F;
                    if (t >= 0.0F && t < 2.5F) {
                        climb = MechPoses.climb(t);
                    }
                }
            }
        }
        if (inMech) {
            boolean hide = climb > 0.92F;
            self.leftArm.visible = !hide;
            self.rightArm.visible = !hide;
            self.leftLeg.visible = !hide;
            self.rightLeg.visible = !hide;
            self.leftSleeve.visible = !hide;
            self.rightSleeve.visible = !hide;
            self.leftPants.visible = !hide;
            self.rightPants.visible = !hide;
            if (ghost != null && ghost.firstPersonBody) {
                self.head.visible = false;
                self.hat.visible = false;
            }

            if (ghost == null) {
                float showdownAge = MechShowdownClient.age(player, 0.0F);
                if (showdownAge >= 242.0F && showdownAge < 300.0F) {
                    // Scream beat: the pilot snaps their head upward as the Sandevistan fires.
                    float snap = Mth.clamp((showdownAge - 242.0F) / 5.0F, 0.0F, 1.0F);
                    snap = snap * snap * (3.0F - 2.0F * snap);
                    float shout = -0.84F;
                    self.head.xRot = Mth.lerp(snap, self.head.xRot, shout);
                }
                if (MechShowdownClient.running(player)) {
                    self.head.xRot -= 0.28F;
                }
                if (player != Minecraft.getInstance().player) {
                    float sa = MechShowdownClient.age(player, 0.0F);
                    if (sa >= 0.0F && sa < 300.0F) {
                        self.head.xRot = self.head.xRot + (0.18F * Mth.sin(ageInTicks * 9.1F) + 0.1F * Mth.sin(ageInTicks * 23.7F));
                        self.head.yRot = self.head.yRot + (0.22F * Mth.sin(ageInTicks * 7.3F + 1.0F) + 0.12F * Mth.sin(ageInTicks * 19.1F));
                        self.head.zRot = self.head.zRot + 0.12F * Mth.sin(ageInTicks * 11.3F + 2.0F);
                    }
                }
                float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
                float death = MechShowdownClient.deathTime(player, partial);
                if (death >= 0.0F) {
                    float t = death;
                    float jerk = (float)Math.exp(-Math.pow((t - 0.28) / 0.14, 2.0));
                    float shake = t < 1.3F ? 0.08F * Mth.sin(t * 41.0F) : 0.0F;
                    float slump = smooth((t - 2.4F) / 1.8F);
                    self.head.xRot = Mth.lerp(slump, self.head.xRot - 0.55F * jerk + shake, 0.95F);
                    self.head.yRot = Mth.lerp(slump, self.head.yRot, 0.25F);
                    self.head.zRot = Mth.lerp(smooth((t - 3.3F) / 1.5F), self.head.zRot, 0.3F);
                    self.body.xRot = Mth.lerp(slump, self.body.xRot, 0.25F);
                }
            }
        }
        // Scream afterimages: floating copies of the pilot's head snapped back mid-shout.
        if (ghost != null && ghost.headOnly) {
            self.body.visible = false;
            self.jacket.visible = false;
            self.leftArm.visible = false;
            self.rightArm.visible = false;
            self.leftLeg.visible = false;
            self.rightLeg.visible = false;
            self.leftSleeve.visible = false;
            self.rightSleeve.visible = false;
            self.leftPants.visible = false;
            self.rightPants.visible = false;
            this.cloak.visible = false;
            self.head.visible = true;
            self.hat.visible = true;
            self.head.xRot = -0.72F;
            self.head.yRot = 0.0F;
            self.head.zRot = 0.0F;
        }
        // Boarding grab animation runs while the player is still outside the suit (MECH is not set
        // yet), exactly like the original BOARD_TIME state data applied unconditionally after the
        // in-mech pose block.
        if (ghost == null && !inMech) {
            long boardStart = player.getAttachedOrElse(ModAttachments.MECH_BOARD_START, 0L);
            if (boardStart > 0L) {
                float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
                float board = (float)(player.level().getGameTime() - boardStart) + partial;
                MechCutscene.knockPose(self, board);
            }
        }
        // Cyberpsychosis death: convulse, buckle to the knees, then go limp as the root tilt
        // (PlayerRendererMechMixin) lays the body down.
        if (ghost == null) {
            float partialNow = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
            float deathAge = PsychosisDeathClient.ageSeconds(player, partialNow);
            if (deathAge >= 0.0F) {
                float conv = 1.0F - smooth(deathAge / 0.9F);
                float buckle = smooth((deathAge - 0.7F) / 0.9F);
                float fall = smooth((deathAge - 1.4F) / 1.4F);
                float shiver = (1.0F - fall) * Mth.sin(deathAge * 37.0F) * 0.14F;
                self.head.xRot = Mth.lerp(buckle, -0.2F * conv + shiver, 0.35F) + fall * 0.45F;
                self.head.yRot = Mth.sin(deathAge * 23.0F) * 0.35F * conv;
                self.head.zRot = Mth.sin(deathAge * 19.0F) * 0.28F * (conv + 0.2F * fall) + fall * 0.22F;
                self.rightArm.xRot = Mth.lerp(buckle, -0.1F + shiver * 1.5F, 0.35F) + fall * 0.25F;
                self.leftArm.xRot = Mth.lerp(buckle, -0.1F - shiver * 1.5F, 0.2F) + fall * 0.15F;
                self.rightArm.zRot = Mth.lerp(buckle, 0.12F, -0.35F) - fall * 0.25F;
                self.leftArm.zRot = Mth.lerp(buckle, -0.12F, 0.35F) + fall * 0.25F;
                self.rightLeg.xRot = -1.15F * buckle + fall * 0.25F;
                self.leftLeg.xRot = -1.0F * buckle + fall * 0.15F;
                self.rightLeg.zRot = 0.12F * buckle;
                self.leftLeg.zRot = -0.12F * buckle;
                self.body.xRot = 0.28F * buckle + 0.25F * fall;
            }
        }
        // Showdown stage figures are seated on the lunar ground (original STAGE_SIT data key).
        if (MechShowdownClient.stageSittingActive()) {
            self.rightArm.xRot = 0.12F;
            self.rightArm.yRot = 0.0F;
            self.rightArm.zRot = 0.2F;
            self.leftArm.xRot = 0.12F;
            self.leftArm.yRot = 0.0F;
            self.leftArm.zRot = -0.2F;
            self.rightLeg.xRot = -1.07F;
            self.rightLeg.yRot = 0.12F;
            self.rightLeg.zRot = 0.0F;
            self.leftLeg.xRot = -1.07F;
            self.leftLeg.yRot = -0.12F;
            self.leftLeg.zRot = 0.0F;
        }
    }

    private static float smooth(float x) {
        x = Math.max(0.0F, Math.min(1.0F, x));
        return x * x * (3.0F - 2.0F * x);
    }
}
