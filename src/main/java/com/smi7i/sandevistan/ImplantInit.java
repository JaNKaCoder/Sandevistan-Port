package com.smi7i.sandevistan;

import com.smi7i.sandevistan.mech.MechManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public class ImplantInit implements ModInitializer {
   public void onInitialize() {
      ModAttachments.init();
      CyberwareMenu.init();
      PayloadTypeRegistry.playC2S().register(OpenCyberwarePayload.TYPE, OpenCyberwarePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(OpenCyberwarePayload.TYPE, (payload, context) -> CyberwareMenu.openFor(context.player()));
      PayloadTypeRegistry.playC2S().register(ActionPayload.TYPE, ActionPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(StatePayload.TYPE, StatePayload.CODEC);
      PayloadTypeRegistry.playS2C().register(ActiveUsersPayload.TYPE, ActiveUsersPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(FreezePayload.TYPE, FreezePayload.CODEC);
      PayloadTypeRegistry.playC2S().register(LegJumpPayload.TYPE, LegJumpPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         LegJumpPayload.TYPE, (payload, context) -> FortifiedAnklesServer.onChargeJump(context.player(), payload.charge())
      );
      FortifiedAnklesServer.init();
      PayloadTypeRegistry.playC2S().register(LegDashPayload.TYPE, LegDashPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         LegDashPayload.TYPE, (payload, context) -> LeeroyLigamentServer.onDash(context.player(), payload.sandevistanBoosted())
      );
      LeeroyLigamentServer.init();
      PayloadTypeRegistry.playC2S().register(MantisTogglePayload.TYPE, MantisTogglePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(MantisTogglePayload.TYPE, (payload, context) -> MantisBladesServer.onToggle(context.player()));
      PayloadTypeRegistry.playC2S().register(MantisLungePayload.TYPE, MantisLungePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         MantisLungePayload.TYPE, (payload, context) -> MantisBladesServer.onLunge(context.player(), payload.targetEntityId())
      );
      MantisBladesServer.init();
      PayloadTypeRegistry.playC2S().register(GorillaChargePayload.TYPE, GorillaChargePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         GorillaChargePayload.TYPE, (payload, context) -> GorillaArmsServer.onChargeState(context.player(), payload.charging())
      );
      PayloadTypeRegistry.playC2S().register(GorillaSlamPayload.TYPE, GorillaSlamPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         GorillaSlamPayload.TYPE, (payload, context) -> GorillaArmsServer.onSlamRequest(context.player(), payload.airborne())
      );
      PayloadTypeRegistry.playS2C().register(GorillaFxPayload.TYPE, GorillaFxPayload.CODEC);
      GorillaArmsServer.init();
      PayloadTypeRegistry.playC2S().register(MonowireTogglePayload.TYPE, MonowireTogglePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(MonowireTogglePayload.TYPE, (payload, context) -> MonowireServer.onToggle(context.player()));
      PayloadTypeRegistry.playC2S().register(MonowireAttackPayload.TYPE, MonowireAttackPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         MonowireAttackPayload.TYPE, (payload, context) -> MonowireServer.onWhipAttack(context.player(), payload.heavy(), payload.swingRight())
      );
      PayloadTypeRegistry.playS2C().register(MonowireFxPayload.TYPE, MonowireFxPayload.CODEC);
      MonowireServer.init();
      PayloadTypeRegistry.playC2S().register(QuickhackUploadPayload.TYPE, QuickhackUploadPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         QuickhackUploadPayload.TYPE,
         (payload, context) -> CyberdeckServer.onUploadRequest(context.player(), payload.targetEntityId(), payload.quickhackOrdinal())
      );
      PayloadTypeRegistry.playC2S().register(QuickhackSelectPayload.TYPE, QuickhackSelectPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         QuickhackSelectPayload.TYPE, (payload, context) -> CyberdeckServer.onSelectQuickhack(context.player(), payload.quickhackOrdinal())
      );
      PayloadTypeRegistry.playS2C().register(QuickhackFxPayload.TYPE, QuickhackFxPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(CapriVoicePayload.TYPE, CapriVoicePayload.CODEC);
      PayloadTypeRegistry.playC2S().register(CapriLocateRequestPayload.TYPE, CapriLocateRequestPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(CapriWaypointPayload.TYPE, CapriWaypointPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         CapriLocateRequestPayload.TYPE, (payload, context) -> CapriLocateServer.handleRequest(context.player(), payload)
      );
      CapriLocateServer.init();
      PayloadTypeRegistry.playC2S().register(CapriRadarRequestPayload.TYPE, CapriRadarRequestPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(CapriRadarResultPayload.TYPE, CapriRadarResultPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         CapriRadarRequestPayload.TYPE, (payload, context) -> CapriRadarServer.handleRequest(context.player(), payload)
      );
      CapriRadarServer.init();
      PayloadTypeRegistry.playC2S().register(CapriRedstoneHackPayload.TYPE, CapriRedstoneHackPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         CapriRedstoneHackPayload.TYPE, (payload, context) -> CapriRedstoneServer.handleRemoteHack(context.player(), payload)
      );
      CapriRedstoneServer.init();
      PayloadTypeRegistry.playC2S().register(PlsTogglePayload.TYPE, PlsTogglePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(PlsTogglePayload.TYPE, (payload, context) -> PlsServer.onToggle(context.player()));
      PayloadTypeRegistry.playC2S().register(PlsFirePayload.TYPE, PlsFirePayload.CODEC);
      PayloadTypeRegistry.playS2C().register(PlsSyncPayload.TYPE, PlsSyncPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(PlsFirePayload.TYPE, (payload, context) -> PlsServer.onFireRequest(context.player(), payload.charged()));
      PlsServer.init();
      PayloadTypeRegistry.playC2S().register(KiroshiStatePayload.TYPE, KiroshiStatePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         KiroshiStatePayload.TYPE, (payload, context) -> KiroshiServer.onClientState(context.player(), payload.scannerActive(), payload.priorityTargetId())
      );
      PayloadTypeRegistry.playC2S().register(PerkActionPayload.TYPE, PerkActionPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(PerkSyncPayload.TYPE, PerkSyncPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(PerkActionPayload.TYPE, (payload, context) -> PerkManager.onAction(context.player(), payload));
      PayloadTypeRegistry.playC2S().register(AcrobatDashPayload.TYPE, AcrobatDashPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(AcrobatDashPayload.TYPE, (payload, context) -> PerkManager.onAcrobatAirDash(context.player()));
      PayloadTypeRegistry.playS2C().register(OpenRipperdocPayload.TYPE, OpenRipperdocPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(RipperdocUpgradePayload.TYPE, RipperdocUpgradePayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         RipperdocUpgradePayload.TYPE,
         (payload, context) -> CyberwareUpgradeManager.onUpgradeRequest(context.player(), payload.equipped(), payload.slotIndex())
      );
      PayloadTypeRegistry.playC2S().register(RipperdocCraftPayload.TYPE, RipperdocCraftPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(
         RipperdocCraftPayload.TYPE, (payload, context) -> RipperdocRecipes.onCraftRequest(context.player(), payload.recipeId())
      );
      CyberwareUpgradeManager.init();
      CapriStashManager.init();
      CyberwareLootManager.init();
      CyberdeckServer.init();
      CapriEventsServer.init();
      KiroshiServer.init();
      SkinImplantServer.init();
      CyberwareCapacity.init();
      PerkManager.init();
      ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> SandevistanManager.onAction(context.player(), payload.action()));
      SandevistanManager.init();
      MechManager.init();
   }
}
