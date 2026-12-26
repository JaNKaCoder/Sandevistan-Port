package com.smi7i.sandevistan.mixin.client;

import com.smi7i.sandevistan.GorillaArmsServer;
import com.smi7i.sandevistan.GorillaVariant;
import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MantisVariant;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.MonowireVariant;
import com.smi7i.sandevistan.PlsServer;
import com.smi7i.sandevistan.PlsVariant;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.client.GorillaArmsClient;
import com.smi7i.sandevistan.client.GorillaArmsLayer;
import com.smi7i.sandevistan.client.GorillaArmsRenderer;
import com.smi7i.sandevistan.client.ImplantBackLayer;
import com.smi7i.sandevistan.client.MantisBladesClient;
import com.smi7i.sandevistan.client.MantisBladesLayer;
import com.smi7i.sandevistan.client.MantisBladesRenderer;
import com.smi7i.sandevistan.client.MonowireClient;
import com.smi7i.sandevistan.client.MonowireLayer;
import com.smi7i.sandevistan.client.MonowireRenderer;
import com.smi7i.sandevistan.client.PlsArmsLayer;
import com.smi7i.sandevistan.client.PlsArmsRenderer;
import com.smi7i.sandevistan.client.PlsClient;
import com.smi7i.sandevistan.client.mech.MechMotion;
import com.smi7i.sandevistan.client.mech.MechPushClient;
import com.smi7i.sandevistan.client.mech.MechShowdownClient;
import com.smi7i.sandevistan.client.mech.MechWornLayer;
import com.smi7i.sandevistan.mech.MechManager;
import com.smi7i.sandevistan.mech.MechMeteor;
import com.smi7i.sandevistan.mech.MechSingularity;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererExtractMixin {
   private static final ResourceLocation GLOW_MODEL = ResourceLocation.fromNamespaceAndPath("sandevistan", "sandevistan_glow");
   private static final ResourceLocation DAVID_GLOW_MODEL = ResourceLocation.fromNamespaceAndPath("sandevistan", "sandevistan_david_glow");

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL")
   )
   private void sandevistan$extractImplant(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo ci) {
      boolean mech = ModAttachments.hasMech(entity);
      state.setData(MechWornLayer.IN_MECH, mech);
      state.setData(MechWornLayer.STAGE, false);
      state.setData(MechWornLayer.STAGE_SIT, false);
      long boardStart = (Long)entity.getAttachedOrElse(ModAttachments.MECH_BOARD_START, 0L);
      state.setData(MechWornLayer.BOARD_TIME, boardStart > 0L ? (float)(entity.level().getGameTime() - boardStart) + partialTicks : -1.0F);
      if (mech) {
         MechMotion.Gait gait = MechMotion.apply(entity, state, partialTicks);
         state.setData(MechWornLayer.WALK_TIME, gait.walkTime());
         state.setData(MechWornLayer.WALK_WEIGHT, gait.weight());
         state.setData(MechWornLayer.STRAFE_TIME, gait.strafeTime());
         state.setData(MechWornLayer.STRAFE_WEIGHT, gait.strafeWeight());
         float attackAge = entity instanceof Player pl ? MechManager.attackAge(pl, partialTicks) : -1.0F;
         state.setData(MechWornLayer.ATTACK_TIME, attackAge >= 0.0F ? attackAge / 20.0F : -1.0F);
         if (entity instanceof Player sp) {
            float sa = MechShowdownClient.age(sp, partialTicks);
            state.setData(MechWornLayer.SHOWDOWN_GLITCH, sa >= 0.0F && sa < 300.0F && sp != Minecraft.getInstance().player);
            state.setData(MechWornLayer.GLIDE, MechShowdownClient.running(sp));
            float dt = MechShowdownClient.deathTime(sp, partialTicks);
            state.setData(MechWornLayer.DEATH_TIME, dt);
            if (dt >= 0.0F) {
               state.deathTime = 0.0F;
            }
         }

         long skillStart = (Long)entity.getAttachedOrElse(ModAttachments.MECH_SKILL_START, 0L);
         float skillT = skillStart > 0L ? ((float)(entity.level().getGameTime() - skillStart) + partialTicks) / 20.0F : -1.0F;
         if (entity instanceof Player mp && MechMeteor.isActive(mp)) {
            long ms = MechMeteor.startTime(mp);
            long md = MechMeteor.dropTime(mp);
            long gt = entity.level().getGameTime();
            if (md > 0L) {
               skillT = 2.5F + ((float)(gt - md) + partialTicks) / 20.0F;
            } else {
               skillT = Math.min(1.1F, ((float)(gt - ms) + partialTicks) / 14.0F * 1.1F);
            }
         }

         if (entity instanceof Player sp2 && MechSingularity.isActive(sp2)) {
            long ss = MechSingularity.startTime(sp2);
            long sf = MechSingularity.fireTime(sp2);
            float gt = (float)entity.level().getGameTime() + partialTicks;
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

         state.setData(MechWornLayer.SKILL_TIME, skillT);
         state.setData(MechWornLayer.BANK, MechMotion.bank(entity, partialTicks));
         state.setData(MechWornLayer.LOST, (Integer)entity.getAttachedOrElse(ModAttachments.MECH_LOST, 0));
         state.setData(MechWornLayer.OWNER_ID, entity.getId());
         state.setData(MechWornLayer.HP, entity instanceof LivingEntity le ? le.getHealth() / Math.max(1.0F, le.getMaxHealth()) : 1.0F);
         state.setData(MechWornLayer.PUSH_TIME, entity instanceof Player pp ? MechPushClient.age(pp, partialTicks) / 20.0F : -1.0F);
         long equipStart = (Long)entity.getAttachedOrElse(ModAttachments.MECH_EQUIP_START, 0L);
         float equip = equipStart > 0L ? ((float)(entity.level().getGameTime() - equipStart) + partialTicks) / 20.0F : -1.0F;
         state.setData(MechWornLayer.EQUIP_TIME, equip < 2.5F ? equip : -1.0F);
         state.setData(MechWornLayer.FIRST_PERSON, false);
      }

      state.setData(MechWornLayer.LIQUID, ((Integer)entity.getAttachedOrElse(ModAttachments.MECH_DOSES, 0)).intValue() / 5.0F);
      MantisVariant mantisVariant = !mech && entity instanceof Player mp ? MantisBladesServer.getVariant(mp) : null;
      boolean hasMantis = mantisVariant != null;
      state.setData(MantisBladesLayer.EQUIPPED, hasMantis);
      if (hasMantis) {
         float deploy = MantisBladesClient.getDeployProgress(entity, partialTicks);
         state.setData(MantisBladesLayer.DEPLOY, deploy);
         boolean isLocal = entity == Minecraft.getInstance().player;
         state.setData(MantisBladesLayer.CHARGE, isLocal ? MantisBladesClient.getLungeCharge(partialTicks) : 0.0F);
         state.setData(MantisBladesLayer.HEAT, isLocal ? MantisBladesClient.getHeatBoost(partialTicks) : 0.0F);
         resolve(state, MantisBladesLayer.SEG_BASE, MantisBladesRenderer.templateStack(mantisVariant.baseModel), entity);
         if (deploy > 0.02F) {
            resolve(state, MantisBladesLayer.SEG_ARM, MantisBladesRenderer.templateStack(mantisVariant.armModel), entity);
            resolve(state, MantisBladesLayer.SEG_EDGE, MantisBladesRenderer.templateStack(mantisVariant.edgeModel), entity);
            if (mantisVariant.hasGlow && mantisVariant.edgeGlowModel != null) {
               resolve(state, MantisBladesLayer.SEG_EDGE_GLOW, MantisBladesRenderer.templateStack(mantisVariant.edgeGlowModel), entity);
            } else {
               clear(state, MantisBladesLayer.SEG_EDGE_GLOW);
            }
         } else {
            clear(state, MantisBladesLayer.SEG_ARM);
            clear(state, MantisBladesLayer.SEG_EDGE);
            clear(state, MantisBladesLayer.SEG_EDGE_GLOW);
         }
      } else {
         state.setData(MantisBladesLayer.DEPLOY, 0.0F);
         state.setData(MantisBladesLayer.CHARGE, 0.0F);
         state.setData(MantisBladesLayer.HEAT, 0.0F);
         clear(state, MantisBladesLayer.SEG_BASE);
         clear(state, MantisBladesLayer.SEG_ARM);
         clear(state, MantisBladesLayer.SEG_EDGE);
         clear(state, MantisBladesLayer.SEG_EDGE_GLOW);
      }

      GorillaVariant gorillaVariant = !mech && entity instanceof Player gp ? GorillaArmsServer.getVariant(gp) : null;
      boolean hasGorilla = gorillaVariant != null;
      state.setData(GorillaArmsLayer.EQUIPPED, hasGorilla);
      if (hasGorilla) {
         boolean isLocal = entity == Minecraft.getInstance().player;
         float charge = isLocal ? GorillaArmsClient.getChargeRatio(partialTicks) : ModAttachments.gorillaCharge(entity) / 100.0F;
         state.setData(GorillaArmsLayer.CHARGE, charge);
         state.setData(GorillaArmsLayer.PULSE, isLocal ? GorillaArmsClient.getImpactPulse(partialTicks) : 0.0F);
         resolve(state, GorillaArmsLayer.GAUNTLET, GorillaArmsRenderer.templateStack(gorillaVariant.gauntletModel), entity);
         if (gorillaVariant.hasGlow && gorillaVariant.gauntletGlowModel != null) {
            resolve(state, GorillaArmsLayer.GAUNTLET_GLOW, GorillaArmsRenderer.templateStack(gorillaVariant.gauntletGlowModel), entity);
         } else {
            clear(state, GorillaArmsLayer.GAUNTLET_GLOW);
         }
      } else {
         state.setData(GorillaArmsLayer.CHARGE, 0.0F);
         state.setData(GorillaArmsLayer.PULSE, 0.0F);
         clear(state, GorillaArmsLayer.GAUNTLET);
         clear(state, GorillaArmsLayer.GAUNTLET_GLOW);
      }

      MonowireVariant monowireVariant = !mech && entity instanceof Player wp ? MonowireServer.getVariant(wp) : null;
      boolean hasMonowire = monowireVariant != null;
      state.setData(MonowireLayer.EQUIPPED, hasMonowire);
      if (hasMonowire) {
         float deploy = MonowireClient.getDeployProgress(entity, partialTicks);
         boolean isLocal = entity == Minecraft.getInstance().player;
         float charge = isLocal ? MonowireClient.getChargeRatio(partialTicks) : ModAttachments.monowireCharge(entity) / 100.0F;
         state.setData(MonowireLayer.DEPLOY, deploy);
         state.setData(MonowireLayer.CHARGE, charge);
         state.setData(MonowireLayer.VARIANT, monowireVariant);
         resolve(state, MonowireLayer.EMITTER, MonowireRenderer.templateStack(monowireVariant.emitterModel), entity);
         resolve(state, MonowireLayer.EMITTER_GLOW, MonowireRenderer.templateStack(monowireVariant.emitterGlowModel), entity);
      } else {
         state.setData(MonowireLayer.DEPLOY, 0.0F);
         state.setData(MonowireLayer.CHARGE, 0.0F);
         state.setData(MonowireLayer.VARIANT, null);
         clear(state, MonowireLayer.EMITTER);
         clear(state, MonowireLayer.EMITTER_GLOW);
      }

      PlsVariant plsVariant = !mech && entity instanceof Player pp ? PlsServer.getVariant(pp) : null;
      boolean hasPls = plsVariant != null;
      state.setData(PlsArmsLayer.EQUIPPED, hasPls);
      if (hasPls) {
         boolean isLocal = entity == Minecraft.getInstance().player;
         float deploy = PlsClient.getDeployProgress(entity, partialTicks);
         state.setData(PlsArmsLayer.VARIANT, plsVariant);
         state.setData(PlsArmsLayer.RIGHT_ARM, entity.getMainArm() == HumanoidArm.RIGHT);
         state.setData(PlsArmsLayer.DEPLOY, deploy);
         state.setData(PlsArmsLayer.CHARGE, isLocal ? PlsClient.getChargeProgress(partialTicks) : 0.0F);
         state.setData(PlsArmsLayer.RECOIL, isLocal ? PlsClient.getRecoil(partialTicks) : 0.0F);
         resolve(state, PlsArmsLayer.SEG_BASE, PlsArmsRenderer.segmentStack(plsVariant, "base", false), entity);
         resolve(state, PlsArmsLayer.SEG_BASE_GLOW, PlsArmsRenderer.segmentStack(plsVariant, "base", true), entity);
         resolve(state, PlsArmsLayer.SEG_HATCH, PlsArmsRenderer.segmentStack(plsVariant, "hatch", false), entity);
         resolve(state, PlsArmsLayer.SEG_HATCH_GLOW, PlsArmsRenderer.segmentStack(plsVariant, "hatch", true), entity);
         if (deploy > 0.02F) {
            resolve(state, PlsArmsLayer.SEG_BARREL, PlsArmsRenderer.segmentStack(plsVariant, "barrel", false), entity);
            resolve(state, PlsArmsLayer.SEG_BARREL_GLOW, PlsArmsRenderer.segmentStack(plsVariant, "barrel", true), entity);
         } else {
            clear(state, PlsArmsLayer.SEG_BARREL);
            clear(state, PlsArmsLayer.SEG_BARREL_GLOW);
         }
      } else {
         state.setData(PlsArmsLayer.VARIANT, null);
         state.setData(PlsArmsLayer.DEPLOY, 0.0F);
         state.setData(PlsArmsLayer.CHARGE, 0.0F);
         state.setData(PlsArmsLayer.RECOIL, 0.0F);
         clear(state, PlsArmsLayer.SEG_BASE);
         clear(state, PlsArmsLayer.SEG_BASE_GLOW);
         clear(state, PlsArmsLayer.SEG_HATCH);
         clear(state, PlsArmsLayer.SEG_HATCH_GLOW);
         clear(state, PlsArmsLayer.SEG_BARREL);
         clear(state, PlsArmsLayer.SEG_BARREL_GLOW);
      }

      ItemStack implant = (ItemStack)entity.getAttached(ModAttachments.IMPLANT);
      if (implant != null && SandevistanManager.isAnySandevistan(implant)) {
         resolve(state, ImplantBackLayer.IMPLANT_ITEM, implant, entity);
         ItemStack glow = implant.copyWithCount(1);
         glow.set(DataComponents.ITEM_MODEL, SandevistanManager.isDavidSandevistan(implant) ? DAVID_GLOW_MODEL : GLOW_MODEL);
         resolve(state, ImplantBackLayer.IMPLANT_GLOW, glow, entity);
         state.setData(ImplantBackLayer.CYBERDECK_RAM_RATIO, -1.0F);
      } else {
         clear(state, ImplantBackLayer.IMPLANT_ITEM);
         clear(state, ImplantBackLayer.IMPLANT_GLOW);
         state.setData(ImplantBackLayer.CYBERDECK_RAM_RATIO, -1.0F);
      }
   }

   private static void resolve(AvatarRenderState state, RenderStateDataKey<ItemStackRenderState> key, ItemStack stack, Avatar entity) {
      ItemStackRenderState item = (ItemStackRenderState)state.getData(key);
      if (item == null) {
         item = new ItemStackRenderState();
         state.setData(key, item);
      }

      Minecraft.getInstance().getItemModelResolver().updateForLiving(item, stack, ItemDisplayContext.NONE, entity);
   }

   private static void clear(AvatarRenderState state, RenderStateDataKey<ItemStackRenderState> key) {
      ItemStackRenderState item = (ItemStackRenderState)state.getData(key);
      if (item != null) {
         item.clear();
      }
   }
}
