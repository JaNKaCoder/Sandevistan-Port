package com.smi7i.sandevistan.client;

import com.smi7i.sandevistan.client.mech.MechWornRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;

/**
 * Pose snapshot for a Sandevistan afterimage. 1.21.1 renders entities directly instead of
 * extracting immutable render states, so the full player pose (rotations, walk animation, swing,
 * use-item state, pose and equipment) is sampled and re-applied to the render-only clone.
 */
public class AfterimageRenderState {
    public double x;
    public double y;
    public double z;
    public float yRot;
    public float xRot;
    public float headRot;
    public float bodyRot;
    public float yRotO;
    public float xRotO;
    public float headRotO;
    public float bodyRotO;
    public int tickCount;
    public float walkAnimationSpeed;
    public float walkAnimationPos;
    public float walkAnimationSpeedOld;
    public boolean sprinting;
    public boolean crouching;
    public boolean swimming;
    public boolean fallFlying;
    public boolean autoSpinAttack;
    public boolean usingItem;
    public boolean swinging;
    public InteractionHand useItemHand = InteractionHand.MAIN_HAND;
    public int useItemRemaining;
    public float attackAnim;
    public float oAttackAnim;
    public int swingTime;
    public int hurtTime;
    public int deathTime;
    public HumanoidArm mainArm = HumanoidArm.RIGHT;
    public Pose pose = Pose.STANDING;
    public ItemStack mainHand = ItemStack.EMPTY;
    public ItemStack offHand = ItemStack.EMPTY;
    public ItemStack feet = ItemStack.EMPTY;
    public ItemStack legs = ItemStack.EMPTY;
    public ItemStack chest = ItemStack.EMPTY;
    public ItemStack head = ItemStack.EMPTY;
    public double boundingBoxHeight = 1.8D;
    public int afterimageColor = -1;
    public long bornTick;
    public int index;
    public boolean psychosis;
    public boolean david;
    public int ownerEntityId = -1;
    public boolean allowWithoutSandevistan = false;
    /** Render scale multiplier (used by showdown scream afterimages). */
    public float scale = 1.0F;
    /** When non-negative, overrides the configured palette colour (0xRRGGBB). */
    public int forcedRgb = -1;
    /** Scream echo: draw only the pilot head (no body, arms or legs). */
    public boolean headOnly;
    /** Showdown clone: tint the brightened exoskeleton silhouette instead of the dark shell texture. */
    public boolean brightMech;
    /** Worn exoskeleton snapshot; null for a pilot without a suit. */
    public MechWornRenderer.GhostPose mechGhost;
}
