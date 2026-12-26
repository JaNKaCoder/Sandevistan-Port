package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.smi7i.sandevistan.AcrobatDashPayload;
import com.smi7i.sandevistan.ActionPayload;
import com.smi7i.sandevistan.CyberwareMenu;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.ModBlocks;
import com.smi7i.sandevistan.OpenCyberwarePayload;
import com.smi7i.sandevistan.OpenRipperdocPayload;
import com.smi7i.sandevistan.PerkManager;
import com.smi7i.sandevistan.PerkNode;
import com.smi7i.sandevistan.PerkSyncPayload;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.StatePayload;
import com.smi7i.sandevistan.client.compat.EmfCompat;
import com.smi7i.sandevistan.client.mech.MechClient;
import com.smi7i.sandevistan.client.mob.ModEntitiesClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.resources.ResourceLocation;

public class SandevistanInputClient implements ClientModInitializer {
   public static KeyMapping TOGGLE;
   public static KeyMapping DEFRAG;
   public static KeyMapping OPEN_CYBERWARE;
   public static KeyMapping SETTINGS;
   private boolean prevDown;
   private boolean prevAcrobatJump;
   private int acrobatDashCd;

   public void onInitializeClient() {
      Category category = Category.register(ResourceLocation.fromNamespaceAndPath("sandevistan", "main"));
      TOGGLE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.toggle", Type.KEYSYM, 86, category));
      DEFRAG = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.defrag", Type.KEYSYM, 78, category));
      OPEN_CYBERWARE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.open_cyberware", Type.KEYSYM, 75, category));
      MenuScreens.register(CyberwareMenu.TYPE, CyberwareScreen::new);
      BlockEntityRenderers.register(ModBlocks.ARASAKA_CASE_BE, ArasakaCaseRenderer::new);
      KiroshiClient.init(category);
      CyberdeckClient.init(category);
      CapriDialogueManager.init();
      CapriCommandsClient.init(category);
      CapriHoloRenderer.init();
      MechClient.init(category);
      ModEntitiesClient.init();
      SETTINGS = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.sandevistan.settings", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
      ClientPlayNetworking.registerGlobalReceiver(
         StatePayload.TYPE,
         (payload, context) -> ClientSandevistanState.update(
            payload.active(), payload.ticksLeft(), payload.streak(), payload.overheatTicks(), payload.psychosisTicks(), payload.defragTicks()
         )
      );
      ClientPlayNetworking.registerGlobalReceiver(PerkSyncPayload.TYPE, (payload, context) -> {
         LocalPlayer player = Minecraft.getInstance().player;
         if (player != null) {
            player.setAttached(ModAttachments.PERKS, payload.data());
         }

         switch (payload.eventKind()) {
            case 1:
               HoloToast.show("РЕПУТАЦИЯ ПОВЫШЕНА", () -> "+1 ОЧКО НАВЫКОВ [K]", 2943221);
               break;
            case 2:
               MantisBladesClient.resetLungeCooldown();
               HoloToast.show("КРОВАВЫЙ ТАНЕЦ", () -> "КД LUNGE СБРОШЕН • +2 HP", 16725320);
               break;
            case 3:
               SandevistanGlitchHud.triggerOverclockFlash(18);
               break;
            case 4:
               HoloToast.show("БЕГУЩИЙ ПО КРАЮ // ЯРОСТЬ", () -> "+25% КРИТ НА 6с", 16107576);
         }
      });
      ClientPlayNetworking.registerGlobalReceiver(OpenRipperdocPayload.TYPE, (payload, context) -> Minecraft.getInstance().gui.setScreen(new RipperdocScreen()));
      CyberwareTooltipClient.init();
      SandevistanHud.init();
      PsychosisController.init();
      ImplantBackLayer.init();
      MantisBladesLayer.init();
      GorillaArmsLayer.init();
      MonowireLayer.init();
      PlsArmsLayer.init();
      SandevistanBars.init();
      ImplantSlotsHud.init();
      SlowMotionClient.init();
      ClientZones.init();
      PlayerFreeze.init();
      PsychosisSoul.init();
      SandevistanSounds.init();
      SandevistanFlash.init();
      SandevistanCooldownPopup.init();
      Holo3D.init();
      HitBurst.init();
      EmfCompat.init();
      SandevistanAfterimages.init();
      SandevistanGlitchHud.init();
      FortifiedAnklesClient.init();
      LeeroyLigamentClient.init(category);
      MantisBladesClient.init(category);
      GorillaArmsClient.init();
      MonowireClient.init();
      PlsClient.init(category);
      SandevistanHudDistortion.init();
      ClientTickEvents.END_CLIENT_TICK.register(this::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> ClientSandevistanState.reset());
   }

   private void tick(Minecraft client) {
      if (client.player == null) {
         ClientSandevistanState.holdTicks = 0;
         this.prevDown = false;
         ClientSandevistanState.tickVisuals();
      } else {
         boolean hasImplant = SandevistanManager.hasAnySandevistan(client.player);
         boolean isDavid = SandevistanManager.hasDavidSandevistan(client.player);
         boolean down = TOGGLE.isDown() && client.gui.screen() == null;
         if (ClientSandevistanState.psychosis()) {
            ClientSandevistanState.holdTicks = 0;
         } else if (isDavid) {
            ClientSandevistanState.holdTicks = 0;
            if (down && !this.prevDown) {
               if (ClientSandevistanState.active) {
                  ClientPlayNetworking.send(new ActionPayload(1));
               } else if (!ClientSandevistanState.recharging()) {
                  ClientPlayNetworking.send(new ActionPayload(0));
               }
            }
         } else if (!ClientSandevistanState.active && ClientSandevistanState.recharging()) {
            ClientSandevistanState.holdTicks = 0;
            if (down && !this.prevDown && hasImplant) {
               SandevistanCooldownPopup.show();
            }
         } else if (ClientSandevistanState.active) {
            ClientSandevistanState.holdTicks = 0;
            if (down && !this.prevDown) {
               ClientPlayNetworking.send(new ActionPayload(1));
            }
         } else if (down && hasImplant) {
            ClientSandevistanState.holdTicks++;
            if (ClientSandevistanState.holdTicks == 40) {
               ClientPlayNetworking.send(new ActionPayload(0));
            }
         } else {
            ClientSandevistanState.holdTicks = 0;
         }

         this.prevDown = down;

         while (SETTINGS.consumeClick()) {
            client.gui.setScreen(new SandevistanConfigScreen(null));
         }

         while (OPEN_CYBERWARE.consumeClick()) {
            if (client.gui.screen() == null && !client.player.isSpectator()) {
               ClientPlayNetworking.send(new OpenCyberwarePayload());
            }
         }

         while (DEFRAG.consumeClick()) {
            if (ClientSandevistanState.defragReady()) {
               client.gui.setScreen(new MemoryDefragScreen());
            } else if (ClientSandevistanState.streak <= 0) {
               HoloToast.show("ПАМЯТЬ В ПОРЯДКЕ", () -> "нечего очищать", 2810048);
            } else {
               HoloToast.show("ДЕФРАГМЕНТАЦИЯ НЕДОСТУПНА", () -> {
                  int s = (ClientSandevistanState.defragTicks + 19) / 20;
                  return String.format("доступна через %d:%02d", s / 60, s % 60);
               }, 16726602);
            }
         }

         ClientSandevistanState.tickVisuals();
         if (this.acrobatDashCd > 0) {
            this.acrobatDashCd--;
         }

         boolean jumpDown = client.options.keyJump.isDown() && client.gui.screen() == null;
         if (jumpDown
            && !this.prevAcrobatJump
            && this.acrobatDashCd <= 0
            && !client.player.onGround()
            && !client.player.isInWater()
            && !client.player.getAbilities().flying
            && !ModAttachments.hasMech(client.player)
            && PerkManager.has(client.player, PerkNode.REFLEX_ACROBAT)) {
            this.acrobatDashCd = 80;
            ClientPlayNetworking.send(new AcrobatDashPayload());
         }

         this.prevAcrobatJump = jumpDown;
      }
   }
}
