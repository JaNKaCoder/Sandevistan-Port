package com.smi7i.sandevistan.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.smi7i.sandevistan.AcrobatDashPayload;
import com.smi7i.sandevistan.ActionPayload;
import com.smi7i.sandevistan.FortifiedAnklesServer;
import com.smi7i.sandevistan.GorillaArmsServer;
import com.smi7i.sandevistan.GorillaChargePayload;
import com.smi7i.sandevistan.GorillaSlamPayload;
import com.smi7i.sandevistan.LeeroyLigamentServer;
import com.smi7i.sandevistan.MantisBladesServer;
import com.smi7i.sandevistan.MantisLungePayload;
import com.smi7i.sandevistan.MantisTogglePayload;
import com.smi7i.sandevistan.ModAttachments;
import com.smi7i.sandevistan.MonowireAttackPayload;
import com.smi7i.sandevistan.MonowireServer;
import com.smi7i.sandevistan.MonowireTogglePayload;
import com.smi7i.sandevistan.OpenCyberwarePayload;
import com.smi7i.sandevistan.PerkManager;
import com.smi7i.sandevistan.PerkNode;
import com.smi7i.sandevistan.PerkSyncPayload;
import com.smi7i.sandevistan.PlsFirePayload;
import com.smi7i.sandevistan.PlsServer;
import com.smi7i.sandevistan.PlsSyncPayload;
import com.smi7i.sandevistan.PlsTogglePayload;
import com.smi7i.sandevistan.Sandevistan;
import com.smi7i.sandevistan.SandevistanManager;
import com.smi7i.sandevistan.StatePayload;
import com.smi7i.sandevistan.mech.MechStatePayload;
import com.smi7i.sandevistan.client.mech.MechClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Client input and state bridge for the 1.21.1 port.
 *
 * <p>The original 26.2 client bundled HUD/world render-state code in the same classes. That rendering
 * layer is not part of the 1.21.1 extract-free pipeline yet, so gameplay input and server-backed state
 * are kept here independently of rendering.</p>
 */
public class SandevistanClient implements ClientModInitializer {
    private static final String CATEGORY = "key.category.sandevistan.main";
    private static final int CHARGE_JUMP_MIN_TICKS = 4;
    private static final int PLS_CHARGE_TICKS = 20;

    private static KeyMapping toggleKey;
    private static KeyMapping openCyberwareKey;
    private static KeyMapping defragKey;
    private static KeyMapping settingsKey;

    private boolean prevSandevistanDown;
    private int acrobatDashCooldown;

    @Override
    public void onInitializeClient() {
        ClientResources.init();
        ClientRenderers.init();
        toggleKey = register("key.sandevistan.toggle", 86); // V
        openCyberwareKey = register("key.sandevistan.open_cyberware", 75); // K
        defragKey = register("key.sandevistan.defrag", 78); // N
        settingsKey = register("key.sandevistan.settings", InputConstants.UNKNOWN.getValue());
        SandevistanInputClient.TOGGLE = toggleKey;
        SandevistanInputClient.OPEN_CYBERWARE = openCyberwareKey;
        SandevistanInputClient.DEFRAG = defragKey;
        SandevistanInputClient.SETTINGS = settingsKey;
        MenuScreens.register(com.smi7i.sandevistan.CyberwareMenu.TYPE, CyberwareScreen::new);

        ClientPlayNetworking.registerGlobalReceiver(StatePayload.TYPE, (payload, context) ->
                ClientSandevistanState.update(
                        payload.active(), payload.ticksLeft(), payload.streak(),
                        payload.overheatTicks(), payload.psychosisTicks(), payload.defragTicks()));
        ClientPlayNetworking.registerGlobalReceiver(PerkSyncPayload.TYPE, (payload, context) -> {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                player.setAttached(ModAttachments.PERKS, payload.data());
            }
            // Server-side progression / combat events used to be dropped by the bridge. Keep the
            // original 26.2 dispatch so the HUD feedback, lunge reset and overclock flash fire.
            switch (payload.eventKind()) {
                case 1 -> HoloToast.show("РЕПУТАЦИЯ ПОВЫШЕНА", () -> "+1 ОЧКО НАВЫКОВ [K]", 2943221);
                case 2 -> {
                    MantisBladesClient.resetLungeCooldown();
                    HoloToast.show("КРОВАВЫЙ ТАНЕЦ", () -> "КД LUNGE СБРОШЕН • +2 HP", 16725320);
                }
                case 3 -> SandevistanGlitchHud.triggerOverclockFlash(18);
                case 4 -> HoloToast.show("БЕГУЩИЙ ПО КРАЮ // ЯРОСТЬ", () -> "+25% КРИТ НА 6с", 16107576);
                default -> { }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(com.smi7i.sandevistan.OpenRipperdocPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    if (context.client().player != null && context.client().screen == null) {
                        context.client().setScreen(new RipperdocScreen());
                    }
                }));
        FortifiedAnklesClient.init();
        LeeroyLigamentClient.init(CATEGORY);
        ParryClient.init();
        SlowMotionClient.init();
        ClientZones.init();
        PlayerFreeze.init();
        // Native 1.21.1 UI/HUD/world-effect modules. Gameplay input stays centralised in this class.
        CyberwareTooltipClient.init();
        Holo3D.init();
        SandevistanHud.init();
        SandevistanFlash.init();
        SandevistanCooldownPopup.init();
        SandevistanBars.init();
        SandevistanGlitchHud.init();
        ImplantSlotsHud.init();
        SandevistanHudDistortion.init();
        KiroshiClient.init(CATEGORY);
        CyberdeckClient.init(CATEGORY);
        CapriDialogueManager.init();
        CapriCommandsClient.init(CATEGORY);
        CapriHoloRenderer.init();
        SandevistanAfterimages.init();
        PsychosisController.init();
        PsychosisSoul.init();
        FortifiedAnklesRenderer.init();
        LeeroyDashRenderer.init();
        HitBurst.init();
        MechClient.init(CATEGORY);
        // These are the full native ports of the original gameplay clients. They own their own
        // keybinds, ticks, sound triggers, FX spawns and payload receivers.
        SandevistanSounds.init();
        MantisBladesClient.init(CATEGORY);
        GorillaArmsClient.init();
        MonowireClient.init();
        PlsClient.init(CATEGORY);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientSandevistanState.reset();
            this.prevSandevistanDown = false;
            this.acrobatDashCooldown = 0;
            FortifiedAnklesClient.reset();
            LeeroyLigamentClient.reset();
            MantisBladesClient.reset();
            GorillaArmsClient.reset();
            MonowireClient.reset();
            PlsClient.reset();
        });
        Sandevistan.LOGGER.info("Sandevistan: client init (input/state bridge)");
    }

    private static KeyMapping register(String name, int keyCode) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyMapping(name, InputConstants.Type.KEYSYM, keyCode, CATEGORY));
    }

    public static KeyMapping getOpenCyberwareKey() {
        return openCyberwareKey;
    }

    public static KeyMapping getPlsFireKey() {
        return PlsClient.FIRE_KEY;
    }

    private void tick(Minecraft mc) {
        AfterimagePaletteProbe.tick(mc);
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            ClientSandevistanState.holdTicks = 0;
            this.prevSandevistanDown = false;
            ClientSandevistanState.tickVisuals();
            return;
        }

        while (openCyberwareKey != null && openCyberwareKey.consumeClick()) {
            if (mc.screen == null && !player.isSpectator()) {
                ClientPlayNetworking.send(new OpenCyberwarePayload());
            }
        }
        while (defragKey != null && defragKey.consumeClick()) {
            if (mc.screen == null && !player.isSpectator()) {
                if (ClientSandevistanState.defragReady()) {
                    mc.setScreen(new MemoryDefragScreen());
                } else {
                    HoloToast.show("ДЕФРАГМЕНТАЦИЯ НЕДОСТУПНА", () -> ClientSandevistanState.streak <= 0 ? "нечего очищать" : "нужна серия убийств", 16726602);
                }
            }
        }
        while (settingsKey != null && settingsKey.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new SandevistanConfigScreen(null));
            }
        }

        boolean noScreen = mc.screen == null;
        tickSandevistan(mc, player, noScreen);
        tickAcrobatDash(player, noScreen);
        ClientSandevistanState.tickVisuals();
        if (this.acrobatDashCooldown > 0) {
            this.acrobatDashCooldown--;
        }
    }

    private void tickSandevistan(Minecraft mc, LocalPlayer player, boolean noScreen) {
        boolean hasImplant = SandevistanManager.hasAnySandevistan(player);
        boolean isDavid = SandevistanManager.hasDavidSandevistan(player);
        boolean down = toggleKey.isDown() && noScreen;
        if (ClientSandevistanState.psychosis()) {
            ClientSandevistanState.holdTicks = 0;
        } else if (isDavid) {
            ClientSandevistanState.holdTicks = 0;
            if (down && !this.prevSandevistanDown) {
                if (ClientSandevistanState.active) {
                    ClientPlayNetworking.send(new ActionPayload(1));
                } else if (!ClientSandevistanState.recharging()) {
                    ClientPlayNetworking.send(new ActionPayload(0));
                }
            }
        } else if (!ClientSandevistanState.active && ClientSandevistanState.recharging()) {
            ClientSandevistanState.holdTicks = 0;
            if (down && !this.prevSandevistanDown && hasImplant) {
                SandevistanCooldownPopup.show();
            }
        } else if (ClientSandevistanState.active) {
            ClientSandevistanState.holdTicks = 0;
            if (down && !this.prevSandevistanDown) {
                ClientPlayNetworking.send(new ActionPayload(1));
            }
        } else if (down && hasImplant) {
            ClientSandevistanState.holdTicks++;
            if (ClientSandevistanState.holdTicks == ClientSandevistanState.HOLD_TICKS) {
                ClientPlayNetworking.send(new ActionPayload(0));
            }
        } else {
            ClientSandevistanState.holdTicks = 0;
        }
        this.prevSandevistanDown = down;
    }

    private void tickAcrobatDash(LocalPlayer player, boolean noScreen) {
        boolean jumpDown = Minecraft.getInstance().options.keyJump.isDown() && noScreen;
        if (jumpDown && !this.prevAcrobatJumpDown && this.acrobatDashCooldown <= 0
                && !player.onGround() && !player.isInWater() && !player.getAbilities().flying
                && !ModAttachments.hasMech(player) && PerkManager.has(player, PerkNode.REFLEX_ACROBAT)) {
            this.acrobatDashCooldown = 80;
            ClientPlayNetworking.send(new AcrobatDashPayload());
        }
        this.prevAcrobatJumpDown = jumpDown;
    }

    private boolean prevAcrobatJumpDown;
}
