# PNG'sCyberPunk (Sandevistan) — Fabric 1.21.1 port

Original mod and authorship: **smi7i, Pngeshni**. License: **CC0-1.0** (original `LICENSE_sandevistan` kept in `src/main/resources/`).

The original targeted Minecraft 26.2 / Java 25. This project ports it to Minecraft 1.21.1 / Java 21 with Fabric. Decompiled original sources are kept in `../_decompiled-1.0.0`; the original client sources still awaiting a native rewrite are backed up in `deferred-client/`.

## Working on 1.21.1

- Loom 1.10.5, Gradle 8.13, Minecraft 1.21.1, Fabric API 0.116.19+1.21.1, official Mojang mappings.
- All common/server registries, items, blocks, entities, attachments, payloads, implant/perk/capri/mech server logic and 14 server mixins.
- Converted items/models, recipes, sounds, textures, `lens` shader and lang resources.
- Client gameplay bridge: Sandevistan toggle/charge (`V`), arm deploy/stow (`C`), PLS fire (`X` or hold RMB when deployed), Gorilla charge/slam, Monowire attacks, Mantis lunge, Fortified Ankles charge jump, Leeroy/Acrobat dash, parry, server-synchronised state and perks.
- Holographic cyberware/perk UI (`K`), Ripperdoc upgrades/crafting screen, memory-defrag minigame (`N`), config screen, Capri prompt/radial screens, creative implant tab, tooltip card pipeline and item/component tooltip hooks.
- Native-compatible HUD/state modules: Kiroshi scanner/zoom/telemetry, Cyberdeck scanner and world effects, Sandevistan tint/flash/glitch/cooldown/bars, implant slots HUD, PLS charge HUD, Capri dialogue/radar/waypoint/desktop-pet overlay, mech cockpit/life/cutscene HUD, command bridge (`/capri ...`).
- World effects adapted through `WorldRenderEvents.LAST` immediate buffers: fortified-ankle rings, dash trails, hit bursts, cyberdeck/Mantis/Monowire/Gorilla/PLS effect classes that used the submit-node API, Capri hologram renderer, 3D holo panels/toasts and afterimage player ghost trail.
- Capri AI/Ollama client, config and dialogue manager compiled for 1.21.1 (no API key required; offline fallback).
- Optional ModMenu/EMF integration is disabled: the 26.2 APIs are not available in this 1.21.1 dependency set. Basic game runs without them.

## Simplified or still deferred

The 26.2 render-state extraction architecture (`extract*`, `AvatarRenderState`, `ItemStackRenderState`, `SubmitNodeCollector` models, custom `RenderPipeline` builders) has no direct 1.21.1 equivalent. In the second port pass:

- Mob renderers use the native `ClientRenderers` humanoid/no-op fallbacks (original textures) instead of the deferred custom emissive/visor/arm layers. The original `client/mob/*Renderer`, `CyberEmissiveLayer`, `MaelstromVisorLayer`, `MobPlsArmLayer`, `CyberMobRenderState` remain in `deferred-client/`.
- First-/third-person custom Gorilla/Mantis/Monowire/PLS arm models and `ImplantBackLayer` are not rendered by native item/model layers yet; their original sources remain in `deferred-client/`. Gameplay events/particles for those implants still work.
- **Mech restored (follow-up):** `MechSuitRenderer` is registered natively for the spawned suit entity, and `MechWornRenderer` draws the animated `MechModel` around every player with the mech attachment (gait/equip/attack/bank/lost-parts poses). `MechFxPayload` and `SingularityFxPayload` now have native particle receivers. `MechShowdownClient`/`SkyShatterClient` remain lifecycle shells: server gameplay and payloads are consumed, but the full showdown render stages, singularity lens shader and sky-shatter geometry are still simplified.\n- **Follow-up fixes:** afterimages use a render-only player clone with nameplates disabled and are suppressed while in a mech; `HoloUi.begin` now applies the original X/Y shear matrix so HUD panels have holographic depth again; `OpenRipperdocPayload`, `MechFxPayload`, `SingularityFxPayload`, `ShowdownClonesPayload`, `SkyShatterPayload` are all received by the client.
- `ArasakaCaseRenderer` and `PlsProjectileRenderer` custom visuals remain deferred (native no-op fallback).
- Most client mixins that targeted removed 26.2 extraction/AvatarRenderer stages remain in `deferred-client/mixin/client/`; only the native 1.21.1 input/creative-inventory mixins are registered.
- Drag/drop edge cases, every implant in live gameplay, multiplayer and performance are not exhaustively tested.

## Build and run

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
.\gradlew.bat build
.\gradlew.bat runServer
.\gradlew.bat runClient
python tools\check_res.py
```

The remapped mod jar is `build/libs/sandevistan-1.0.0.jar`.

## Verification

- `gradlew build`: `BUILD SUCCESSFUL`; ~35.2 MB jar contains common, native client bridge/UI/HUD/effects and shim layer.
- `tools/check_res.py`: `RESULT: OK`.
- Real Fabric 1.21.1 dev client launched into the existing `New World` via `--quickPlaySingleplayer "New World"`: 56 mods loaded including `sandevistan 1.0.0`, common/client init and `lens` shader logged, player joined, client stayed responsive with all new HUD/world-effect modules enabled, no mod runtime exceptions; world saved on close. Only a harmless Brigadier ambiguity warning for `/capri scan clear` vs target is logged.
- The earlier six UI screenshots in `docs/ui-port/` cover the holographic cyberware/perk/creative screens. The second pass was validated by build and a live startup/log check, not by new screenshots of every HUD.
