package com.smi7i.sandevistan.mixin;

import com.smi7i.sandevistan.CapriEventsServer;
import com.smi7i.sandevistan.CyberdeckServer;
import com.smi7i.sandevistan.CyberwareUpgradeManager;
import com.smi7i.sandevistan.FortifiedAnklesServer;
import com.smi7i.sandevistan.GorillaArmsServer;
import com.smi7i.sandevistan.KiroshiServer;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.PerkManager;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.SkinImplantServer;
import com.smi7i.sandevistan.mech.MechDeath;
import com.smi7i.sandevistan.mech.MechMeteor;
import com.smi7i.sandevistan.mech.MechShowdown;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDamageMixin {
   @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
   private float sandevistan$reduceDamage(float amount, DamageSource source, float originalAmount) {
      if ((Object)this instanceof ServerPlayer psychDeaths && com.smi7i.sandevistan.PsychosisDeath.isActive(psychDeaths)
          && com.smi7i.sandevistan.PsychosisDeath.age(psychDeaths) < com.smi7i.sandevistan.PsychosisDeath.DURATION) {
         return 0.0F;
      } else if ((Object)this instanceof ServerPlayer cut && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (MechShowdown.inCutscene(cut) || MechMeteor.isHidden(cut))
         )
       {
         return 0.0F;
      } else if ((Object)this instanceof ServerPlayer dying && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && MechDeath.isDying(dying)) {
         return 0.0F;
      } else if ((Object)this instanceof ServerPlayer deflectPlayer
         && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
         && source.getDirectEntity() instanceof Projectile proj
         && SkinImplantServer.tryDeflectProjectile(deflectPlayer, proj)) {
         return 0.0F;
      } else {
         float result = amount;
         if ((Object)this instanceof ServerPlayer player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && SandevistanManager.isDamageReduced(player)) {
            result /= 2.5F;
         }

         if ((Object)this instanceof ServerPlayer pilot
            && ModAttachments.hasMech(pilot)
            && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && !source.is(DamageTypes.WITHER)) {
            result *= 0.22F;
         }

         if ((Object)this instanceof ServerPlayer legsPlayer && source.is(DamageTypeTags.IS_FALL) && FortifiedAnklesServer.hasFortifiedAnkles(legsPlayer)) {
            result = Math.max(0.0F, (result - 4.0F) * 0.5F);
         }

         if ((Object)this instanceof ServerPlayer catPlayer && source.is(DamageTypeTags.IS_FALL)) {
            if (catPlayer.isShiftKeyDown() && PerkManager.hasCatGraceShiftNegate(catPlayer)) {
               return 0.0F;
            }

            result *= PerkManager.catGraceFallDamageMult(catPlayer);
         }

         if ((Object)this instanceof ServerPlayer acrobatPlayer
            && source.is(DamageTypeTags.IS_FALL)
            && acrobatPlayer.isShiftKeyDown()
            && PerkManager.hasAcrobatFallNegate(acrobatPlayer)) {
            return 0.0F;
         } else {
            if ((Object)this instanceof ServerPlayer stomachPlayer
               && PerkManager.hasLeadStomach(stomachPlayer)
               && (
                  source.is(DamageTypeTags.IS_FALL)
                     || (source.is(DamageTypes.MAGIC) || source.is(DamageTypeTags.WITCH_RESISTANT_TO)) && stomachPlayer.hasEffect(MobEffects.POISON)
               )) {
               result *= 0.7F;
            }

            if ((Object)this instanceof ServerPlayer blastPlayer
               && source.is(DamageTypeTags.IS_EXPLOSION)
               && source.getEntity() == blastPlayer
               && PerkManager.hasHardenedFrame(blastPlayer)) {
               result *= 0.15F;
            }

            if ((Object)this instanceof ServerPlayer tierPlayer && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
               if (source.is(DamageTypeTags.IS_EXPLOSION)) {
                  float blastRes = CyberwareUpgradeManager.totalBlastResistance(tierPlayer);
                  if (blastRes > 0.0F) {
                     result *= 1.0F - blastRes;
                  }
               } else if (source.getDirectEntity() instanceof LivingEntity) {
                  float meleeRes = CyberwareUpgradeManager.totalMeleeResistance(tierPlayer);
                  if (meleeRes > 0.0F) {
                     result *= 1.0F - meleeRes;
                  }
               }
            }

            if ((Object)this instanceof ServerPlayer dashPlayer
               && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
               && PerkManager.isDashMitigationActive(dashPlayer)) {
               result *= 0.65F;
            }

            if (source.getEntity() instanceof ServerPlayer attacker && GorillaArmsServer.isArmorPiercing(attacker)) {
               int armor = ((LivingEntity)(Object)this).getArmorValue();
               if (armor > 0) {
                  result += armor * 0.28F;
               }
            }

            if (source.getEntity() instanceof ServerPlayer meleeAttacker) {
               result = KiroshiServer.modifyMeleeDamage(meleeAttacker, (LivingEntity)(Object)this, source, result);
               if (source.getDirectEntity() == meleeAttacker) {
                  result = PerkManager.modifyMeleeCritDamage(meleeAttacker, (LivingEntity)(Object)this, result);
               }
            }

            if ((Object)this instanceof ServerPlayer capriPlayer && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
               if (CyberdeckServer.tryCapriIntercept(capriPlayer, result)) {
                  return 0.0F;
               }

               if (source.is(DamageTypeTags.IS_FALL) && result >= 4.0F) {
                  CapriEventsServer.onFallDamage(capriPlayer, result);
               }
            }

            return result;
         }
      }
   }
}
