package com.smi7i.sandevistan;

import java.util.Locale;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum CyberwareAttunement {
   BODY(PerkBranch.BODY, "Ориентация на силу", "Увеличивает запас здоровья на 0.5 за каждое очко в ветке Силы.", 0.5F, false),
   REFLEX(PerkBranch.REFLEX, "Ориентация на реакцию", "Увеличивает скорость атаки на 1.5% за каждое очко в ветке Реакции.", 1.5F, true),
   TECH(PerkBranch.TECH, "Ориентация на технику", "Увеличивает сопротивление взрывам на 1% за каждое очко в ветке Техники.", 1.0F, true),
   INTELLIGENCE(PerkBranch.INTELLIGENCE, "Ориентация на интеллект", "Ускоряет регенерацию RAM на 2% за каждое очко в ветке Интеллекта.", 2.0F, true),
   COOL(PerkBranch.COOL, "Ориентация на хладнокровие", "Увеличивает урон в ближнем бою на 1.5% за каждое очко в ветке Хладнокровия.", 1.5F, true);

   public final PerkBranch branch;
   public final String titleRu;
   public final String descRu;
   public final float perPoint;
   public final boolean percent;

   CyberwareAttunement(PerkBranch branch, String titleRu, String descRu, float perPoint, boolean percent) {
      this.branch = branch;
      this.titleRu = titleRu;
      this.descRu = descRu;
      this.perPoint = perPoint;
      this.percent = percent;
   }

   public float currentBonus(@Nullable Player player) {
      if (player == null) {
         return 0.0F;
      }

      int pts = PerkManager.get(player).pointsInBranch(this.branch);
      return pts * this.perPoint;
   }

   public String formattedCurrentBonus(@Nullable Player player) {
      float val = this.currentBonus(player);
      boolean whole = Math.abs(val - Math.round(val)) < 0.05F;
      String num = whole ? String.valueOf(Math.round(val)) : String.format(Locale.ROOT, "%.1f", val);
      return "+" + num + (this.percent ? "%" : "");
   }

   @Nullable
   public static CyberwareAttunement of(@Nullable ItemStack stack) {
      if (stack == null || stack.isEmpty() || !ImplantSlot.isAnyImplant(stack)) {
         return null;
      }

      if (stack.is(ModItems.SANDEVISTAN) || stack.is(ModItems.SANDEVISTAN_DAVID)) {
         return REFLEX;
      }

      if (CyberdeckTier.fromStack(stack) != null) {
         return INTELLIGENCE;
      }

      KiroshiType kiroshi = KiroshiType.fromStack(stack);
      if (kiroshi != null) {
         return kiroshi == KiroshiType.SENTRY ? INTELLIGENCE : COOL;
      }

      if (MantisVariant.fromStack(stack) != null) {
         return REFLEX;
      }

      if (GorillaVariant.fromStack(stack) != null) {
         return BODY;
      }

      if (MonowireVariant.fromStack(stack) != null) {
         return INTELLIGENCE;
      }

      if (PlsVariant.fromStack(stack) != null) {
         return TECH;
      }

      SkinImplantType skin = SkinImplantType.fromStack(stack);
      if (skin != null) {
         return switch (skin) {
            case CARAPACE -> BODY;
            case NANO_PLATING -> TECH;
            case COGNITIVE_MESH -> INTELLIGENCE;
         };
      } else if (stack.is(ModItems.FORTIFIED_ANKLES)) {
         return BODY;
      } else {
         return stack.is(ModItems.LEEROY_LIGAMENT_SYSTEM) ? REFLEX : TECH;
      }
   }
}
