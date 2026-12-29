package com.smi7i.sandevistan.client.mech;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.mech.MechManager;
import com.smi7i.sandevistan.mech.MechMeteor;
import com.smi7i.sandevistan.mech.MechSingularity;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import com.smi7i.sandevistan.shim.SubmitNodeCollector;
import com.smi7i.sandevistan.shim.RenderTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Native 1.21.1 replacement for the 26.2 {@code MechWornLayer} render-state layer.
 *
 * <p>The original attached the mech model to the player renderer and used
 * {@code AvatarRendererMechLiftMixin}/{@code PlayerModelMechMixin} to seat and strip the pilot.
 * In 1.21.1 the suit is drawn around each player in world space with the exact same root
 * transform chain the vanilla player renderer used (flip, 0.9375 armor scale, inverse pilot
 * transform, model scale), while {@code PlayerModelMechMixin}/{@code PlayerRendererMechMixin}
 * hide the pilot limbs and lift the player model into the chest.</p>
 */
public final class MechWornRenderer {
    private static boolean installed;
    private static final Map<Integer, Float> PREV_ATTACK = new HashMap<>();
    /** Brightened luminance copy of the shell texture, used to make silhouette clones readable. */
    public static final ResourceLocation AFTERIMAGE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("sandevistan", "textures/entity/mech_suit_afterimage.png");
    /** 1.21.1 PlayerRenderer.scale value that the original 26.2 layer inherited from AvatarRenderer. */
    public static final float PLAYER_RENDER_SCALE = 0.9375F;

    private MechWornRenderer() {
    }

    public static synchronized void init() {
        if (installed) {
            return;
        }
        installed = true;
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || context.consumers() == null || context.camera() == null) {
                return;
            }
            float partial = context.tickCounter().getGameTimeDeltaPartialTick(true);
            Vec3 cam = context.camera().getPosition();
            MultiBufferSource buffers = context.consumers();
            SubmitNodeCollector collector = new SubmitNodeCollector(buffers);
            boolean drew = false;
            for (AbstractClientPlayer player : mc.level.players()) {
                if (!ModAttachments.hasMech(player) || player.isInvisible()) {
                    continue;
                }
                boolean firstPerson = player == mc.player && mc.options.getCameraType().isFirstPerson()
                        && mc.getCameraEntity() == player;
                WornState state = capture(player, partial);
                int light = mc.getEntityRenderDispatcher().getPackedLightCoords(player, partial);
                PoseStack poseStack = new PoseStack();
                // Use the same interpolated entity position as EntityRenderDispatcher/Vanilla
                // entities; raw getX()/getY()/getZ() snapped the suit and pilot at 20 Hz while
                // the interpolated camera and pilot model moved smoothly, making the torso and
                // exoskeleton rattle on every step.
                double px = Mth.lerp(partial, player.xo, player.getX());
                double py = Mth.lerp(partial, player.yo, player.getY());
                double pz = Mth.lerp(partial, player.zo, player.getZ());
                poseStack.translate(px - cam.x, py - cam.y, pz - cam.z);
                float bodyYaw = MechMotion.bodyYaw(player, partial);
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
                // Mirrors LivingEntityRenderer root (flip, player scale). In the original the suit
                // layer inherited the pilot's forward transform from AvatarRenderer.scale and its
                // inverse canceled it exactly; here the suit has its own fresh pose stack, so the
                // net identity must not apply the inverse rotation/offset again (that separated
                // and rotated the suit away from the pilot while moving).
                poseStack.scale(-1.0F, -1.0F, 1.0F);
                poseStack.scale(PLAYER_RENDER_SCALE, PLAYER_RENDER_SCALE, PLAYER_RENDER_SCALE);
                poseStack.scale(-1.0F, -1.0F, 1.0F);
                poseStack.scale(0.0625F, 0.0625F, 0.0625F);
                // First person uses the original first-person body: the suit is rendered around the
                // camera (cull handles let us see through the front wall) and the pilot's torso is
                // drawn inside it below the camera, with the head hidden.
                MechModel.get().submit(state.pose, poseStack, collector, light);
                poseStack.popPose();
                if (firstPerson) {
                    com.smi7i.sandevistan.client.SandevistanAfterimages.renderPilotBody(mc, buffers, cam, player, partial);
                }
                MechWreck.remember(player.getId(), state.pose);
                drew = true;
            }
            if (drew && buffers instanceof MultiBufferSource.BufferSource bufferSource) {
                bufferSource.endBatch();
            }
        });
    }

    /** Lifts a live player model into the mech chest (called from PlayerRenderer.scale TAIL). */
    public static void liftPilot(AbstractClientPlayer player, PoseStack poseStack, float partial) {
        if (!ModAttachments.hasMech(player) || player.isInvisible()) {
            return;
        }
        WornState state = capture(player, partial);
        pilotTransform(poseStack, state, false);
    }

    /** Lifts an afterimage pilot model using its captured worn pose. */
    public static void liftGhostPilot(PoseStack poseStack, GhostPose ghost) {
        pilotTransform(poseStack, ghost.pose, ghost.climb, false);
    }

    public static WornState capture(Player player, float partial) {
        WornState s = new WornState();
        s.age = player.tickCount + partial;
        s.liquid = player.getAttachedOrElse(ModAttachments.MECH_DOSES, 0) / 5.0F;
        s.lost = player.getAttachedOrElse(ModAttachments.MECH_LOST, 0);
        long equipStart = player.getAttachedOrElse(ModAttachments.MECH_EQUIP_START, 0L);
        float equip = equipStart > 0L ? ((float)(player.level().getGameTime() - equipStart) + partial) / 20.0F : -1.0F;
        s.equip = equip >= 0.0F && equip < 2.5F ? equip : -1.0F;
        if (s.equip >= 0.0F) {
            s.pose = MechPoses.equip(s.equip, s.age);
            s.pose.liquid = s.liquid;
            return s;
        }
        MechMotion.Gait gait = MechMotion.apply(player, partial);
        float attackAge = MechManager.attackAge(player, partial);
        float attack = attackAge >= 0.0F ? attackAge / 20.0F : -1.0F;
        s.pose = MechPoses.worn(gait.walkTime(), gait.weight(), gait.strafeTime(), gait.strafeWeight(), s.age, attack);
        s.pose.liquid = s.liquid;
        s.pose.lost = s.lost;
        // Original AvatarRendererExtractMixin state data: glide, skill, push and death animations.
        if (MechShowdownClient.running(player)) {
            MechModel.Anim glide = MechModel.get().anim("glide");
            if (glide != null) {
                s.pose.blend(glide, s.age / 20.0F, 1.0F);
            }
        }
        float skillT = -1.0F;
        long skillStart = player.getAttachedOrElse(ModAttachments.MECH_SKILL_START, 0L);
        if (skillStart > 0L) {
            skillT = ((float)(player.level().getGameTime() - skillStart) + partial) / 20.0F;
        }
        if (MechMeteor.isActive(player)) {
            long ms = MechMeteor.startTime(player);
            long md = MechMeteor.dropTime(player);
            long gt = player.level().getGameTime();
            if (md > 0L) {
                skillT = 2.5F + ((float)(gt - md) + partial) / 20.0F;
            } else {
                skillT = Math.min(1.1F, ((float)(gt - ms) + partial) / 14.0F * 1.1F);
            }
        }
        if (MechSingularity.isActive(player)) {
            long ss = MechSingularity.startTime(player);
            long sf = MechSingularity.fireTime(player);
            float gt = (float)player.level().getGameTime() + partial;
            float age = gt - (float)ss;
            float down = sf > 0L ? gt - (float)sf - 306.0F : -1.0F;
            if (down >= 0.0F) {
                skillT = Math.min(5.0F, 3.0F + down / 20.0F);
            } else if (age < 44.0F) {
                skillT = age / 20.0F;
            } else {
                skillT = 2.2F + 0.4F * (float)Math.sin((age - 44.0F) * 0.05);
            }
        }
        MechModel.Anim skillAnim = MechModel.get().anim("skill");
        if (skillT >= 0.0F && skillAnim != null && skillT < skillAnim.length()) {
            float w = Math.max(0.0F, Math.min(1.0F, Math.min(skillT / 0.15F, (skillAnim.length() - skillT) / 0.2F)));
            s.pose.blend(skillAnim, skillT, w);
        }
        float pushT = MechPushClient.age(player, partial) / 20.0F;
        MechModel.Anim pushAnim = MechModel.get().anim("push");
        if (pushT >= 0.0F && pushAnim != null && pushT < pushAnim.length()) {
            float w = Math.max(0.0F, Math.min(1.0F, Math.min(pushT / 0.12F, (pushAnim.length() - pushT) / 0.25F)));
            s.pose.blend(pushAnim, pushT, w);
        }
        float death = MechShowdownClient.deathTime(player, partial);
        MechModel.Anim deathAnim = MechModel.get().anim("death");
        if (death >= 0.0F && deathAnim != null) {
            float w = Math.max(0.0F, Math.min(1.0F, death / 0.15F));
            s.pose.blend(deathAnim, Math.min(death, deathAnim.length()), w);
            s.pose.glow = MechWornLayer.deathGlow(death);
        }
        float bank = MechMotion.bank(player, partial);
        if (Math.abs(bank) > 0.05F) {
            s.pose.rot("torso")[2] += bank;
            s.pose.rot("left_arm_carrier")[2] += bank * 0.9F;
            s.pose.rot("right_arm_carrier")[2] += bank * 0.9F;
        }
        float hp = player.getHealth() / Math.max(1.0F, player.getMaxHealth());
        if (hp < 0.4F) {
            long slot = (long)(s.age * 0.7F);
            float rnd = (float)((Math.sin(slot * 12.9898 + 4.1) * 43758.5453 % 1.0 + 1.0) % 1.0);
            float off = hp < 0.15F ? 0.55F : (hp < 0.3F ? 0.35F : 0.15F);
            if (rnd < off) {
                s.pose.glow *= 0.1F;
            }
        }
        return s;
    }

    private static float climb(WornState s) {
        return s.equip >= 0.0F ? MechPoses.climb(s.equip) : 1.0F;
    }

    /** Captures the worn suit pose at the same instant as the pilot snapshot. */
    public static GhostPose captureGhost(Player player, float partial) {
        WornState state = capture(player, partial);
        return new GhostPose(state.pose, climb(state), MechMotion.bodyYaw(player, partial));
    }

    /**
     * Draws a translucent, emissive copy of the worn exoskeleton. The caller has already applied
     * the player base transform up to (and including) the 0.9375 player scale.
     */
    public static void submitGhost(PoseStack poseStack, GhostPose ghost, MultiBufferSource buffers, int color) {
        submitGhost(poseStack, ghost, buffers, color, false);
    }

    /**
     * @param bright use the brightened silhouette texture. The real shell texture is very dark
     *               (its RGB is ~22,24,48), so a tinted copy of it is almost black and the pilot
     *               model appears to float without its cyber-skeleton. Showdown clones need a
     *               clearly readable green exoskeleton silhouette, so they use the bright copy.
     */
    public static void submitGhost(PoseStack poseStack, GhostPose ghost, MultiBufferSource buffers,
                                   int color, boolean bright) {
        SubmitNodeCollector collector = new SubmitNodeCollector(buffers);
        poseStack.pushPose();
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.scale(0.0625F, 0.0625F, 0.0625F);
        MechModel.get().submit(ghost.pose, poseStack, collector, 15728880,
                RenderTypes.entityTranslucentEmissive(bright ? AFTERIMAGE_TEXTURE : MechModel.TEXTURE), color);
        poseStack.popPose();
    }

    /** Immutable-by-convention pose snapshot: every capture allocates a fresh {@link MechModel.Pose}. */
    public record GhostPose(MechModel.Pose pose, float climb, float bodyYaw) {
    }

    /** Same inverse torso lift/rotation the original worn layer used to seat the pilot in the chest. */
    private static void pilotTransform(PoseStack poseStack, WornState s, boolean inverse) {
        pilotTransform(poseStack, s.pose, climb(s), inverse);
    }

    private static void pilotTransform(PoseStack poseStack, MechModel.Pose pose, float k, boolean inverse) {
        float lift = k * (13.0F + pose.posY("torso")) + MechPoses.climbHop(k);
        float[] t = pose.rot("torso");
        if (k < 1.0F) {
            t = new float[]{t[0] * k, t[1] * k, t[2] * k};
        }
        boolean rotate = t[0] != 0.0F || t[1] != 0.0F || t[2] != 0.0F;
        float pivot = (lift - 24.0F - pose.posY("torso")) / 16.0F;
        float[] tp = pose.pos("torso");
        float sx = -tp[0] * k / 16.0F;
        float sz = tp[2] * k / 16.0F;
        if (!inverse) {
            poseStack.translate(sx, -lift / 16.0F, sz);
            if (rotate) {
                poseStack.translate(0.0F, pivot, 0.0F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(t[2]));
                poseStack.mulPose(Axis.YP.rotationDegrees(-t[1]));
                poseStack.mulPose(Axis.XP.rotationDegrees(-t[0]));
                poseStack.translate(0.0F, -pivot, 0.0F);
            }
        } else {
            if (rotate) {
                poseStack.translate(0.0F, pivot, 0.0F);
                poseStack.mulPose(Axis.XP.rotationDegrees(t[0]));
                poseStack.mulPose(Axis.YP.rotationDegrees(t[1]));
                poseStack.mulPose(Axis.ZP.rotationDegrees(-t[2]));
                poseStack.translate(0.0F, -pivot, 0.0F);
            }
            // Horizontal compensation only: the inverse lift must not sink the suit into the
            // ground (the pilot lift already happens in the player renderer). Previously this
            // added lift/16, dropping the mech into the floor and leaving the pilot ~1.5 blocks
            // above it.
            poseStack.translate(-sx, 0.0F, -sz);
        }
    }

    public static final class WornState {
        public float age;
        public float liquid;
        public float equip;
        public int lost;
        public MechModel.Pose pose;
    }
}
