package com.smi7i.sandevistan.client.mob;

import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.MonowireVariant;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.mob.MobArmImplant;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.jetbrains.annotations.Nullable;

public class CyberMobRenderState extends HumanoidRenderState {
   public int variant = 0;
   public boolean aiming = false;
   public boolean dashing = false;
   public int shockwaveWindup = 0;
   @Nullable
   public MobArmImplant armImplant = null;
   public float armDeploy = 0.0F;
   public float armCharge = 0.0F;
   public float armPulse = 0.0F;
   @Nullable
   public PlsVariant plsVariant = null;
   @Nullable
   public MantisVariant mantisVariant = null;
   @Nullable
   public GorillaVariant gorillaVariant = null;
   @Nullable
   public MonowireVariant monowireVariant = null;
   public final ItemStackRenderState seg1 = new ItemStackRenderState();
   public final ItemStackRenderState seg1Glow = new ItemStackRenderState();
   public final ItemStackRenderState seg2 = new ItemStackRenderState();
   public final ItemStackRenderState seg2Glow = new ItemStackRenderState();
   public final ItemStackRenderState seg3 = new ItemStackRenderState();
   public final ItemStackRenderState seg3Glow = new ItemStackRenderState();
   public MobArmImplant.BackImplant backImplant = MobArmImplant.BackImplant.NONE;
   public boolean backImplantActive = false;
   public final ItemStackRenderState backItem = new ItemStackRenderState();
   public final ItemStackRenderState backGlow = new ItemStackRenderState();
   public final List<CyberMobRenderState.TrailGhost> trailGhosts = new ArrayList<>();

   public record TrailGhost(
      double relX, double relY, double relZ, float bodyRot, float yHeadRot, float xRot, float walkPos, float walkSpeed, float alpha, boolean altTint
   ) {
   }
}
