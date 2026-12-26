# CLAUDE.MD

Project memory and working rules for Claude Code / AI coding agents in this repository.

## Project

- **Mod:** PNG'sCyberPunk — Sandevistan, a Cyberpunk 2077 / Edgerunners cyberware mod.
- **Original authors:** `smi7i`, `Pngeshni` (original Minecraft 26.2 / Java 25 mod). **License:** CC0-1.0. Always preserve credit and `src/main/resources/LICENSE_sandevistan`.
- **This repository:** a port to **Minecraft 1.21.1 / Java 21 / Fabric**, also run through **NeoForge 21.1.x + Sinytra Connector + Forgified Fabric API**.
- **Canonical project root / git repo:** `F:\WORKSPACE\Sandeviston` (remote `origin`: `https://github.com/JaNKaCoder/Sandevistan-Port`, branch `main`). Commits belong here.
- **Mod Gradle project:** `F:\WORKSPACE\Sandeviston\sandevistan-fabric-1.21.1` (inside the repo root; run Gradle from there).
- `_decompiled-1.0.0/` is the decompiled original 26.2 mod. Read-only reference; do not edit. It and `sandevistan-1.21.1-1.0.0.jar` are local-only and excluded from the repository via `.gitignore` — never commit them.
- `sandevistan-fabric-1.21.1/deferred-client/` is archived original client source awaiting a native rewrite. Do not delete or treat as compiled code.
- Root `F:\WORKSPACE` is a separate, unrelated git repo. Do not commit/clean anything outside `Sandeviston/`.

## Build & verify

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
cd F:\WORKSPACE\Sandeviston\sandevistan-fabric-1.21.1
.\gradlew.bat build --console=plain
python tools\check_res.py
```

- Remapped jar: `sandevistan-fabric-1.21.1/build/libs/sandevistan-1.0.0.jar`.
- Release jar copy: `F:\WORKSPACE\Sandeviston\sandevistan-1.21.1-1.0.0.jar`.
- There are no unit tests. Minimum gate: `gradlew build` succeeds and resource check reports `RESULT: OK`.
- Keep temporary logs out of the repo; clean up any scratch files after debugging.

## Local live-test deployment

This machine's test profile is `F:\Astralrinth\profiles\huynya` (NeoForge 21.1.259 + Sinytra Connector 2.0.0-beta.17 + Forgified Fabric API 0.116.15, ~100 mods).

To deploy a build for the user:

```powershell
Copy-Item build\libs\sandevistan-1.0.0.jar F:\WORKSPACE\Sandeviston\sandevistan-1.21.1-1.0.0.jar -Force
Copy-Item build\libs\sandevistan-1.0.0.jar F:\Astralrinth\profiles\huynya\mods\sandevistan-1.21.1-1.0.0.jar -Force
Remove-Item F:\Astralrinth\profiles\huynya\.cache\connector\sandevistan-1.21.1-1.0.0_mapped_moj_1.21.1.jar* -Force -ErrorAction SilentlyContinue
Get-FileHash F:\Astralrinth\profiles\huynya\mods\sandevistan-1.21.1-1.0.0.jar -Algorithm SHA256
```

Always delete the Connector cache entry after replacing the jar. Report the new SHA256. Never leave probe files in `run/` when handing the profile back to the user.

## Architecture rules

### Source sets
- `src/main` = common/server: registries, items, blocks, entities, attachments, payloads, server gameplay, 14 server mixins.
- `src/client` = client only: screens, HUD, rendering, input, client mixins, client-only renderers.
- **Never** import `net.minecraft.client.*` or `com.smi7i.sandevistan.client.*` from `src/main`.
- Client mixins go only in `src/client/resources/sandevistan.client.mixins.json`; server/common mixins go in `src/main/resources/sandevistan.mixins.json`.

### Client safety
- Any method that can be called on the client (especially `Entity.hurt`, which `ClientboundDamageEventPacket` invokes on the client) must guard server-only logic with `if (!(this.level() instanceof ServerLevel level)) return super...;`. Never cast `this.level()`/`player.level()` to `ServerLevel` unless it is proven server-side or checked with `instanceof`.
- The `ArasakaOperativeEntity.hurt` client-cast crash is a known regression pattern — do not repeat it.

### Fabric 1.21.1 + NeoForge/Connector compatibility
- Keep 26.2 API shims under `com.smi7i.sandevistan.shim.*` — never under `net.minecraft.*` or `net.fabricmc.*` (Connector fails to load those).
- Do not use `@Accessor` interfaces. Use duck interfaces in `com.smi7i.sandevistan.client` plus class mixins with `@Shadow` fields (`SlotMixin`, `AbstractContainerScreenMixin`).
- Connector forbids direct references to classes in the mixin package from outside it; keep helper interfaces out of `com.smi7i.sandevistan.mixin.*`.
- `KeyMappingConflictMixin` must be a no-op on NeoForge. Detect NeoForge by checking `KeyMapping.class.getDeclaredField("keyModifier")` (not `Class.forName` on NeoForge classes) and skip `ci.cancel()`. On Fabric it resolves duplicate key dispatch.
- `CreativeModeInventoryScreenMixin`: detect the tab row from the sign of shadowed `getTabY(tab)` (`< 0` = top). Only redraw the selected custom tab at `renderBg` TAIL when `renderTabButton` was actually called for it on the current page (`selectedTabDrawn` flag). Do not reintroduce reflection to `getCurrentPage()/isTop()`.
- NeoForge key options format uses `key.keyboard.<key>:SHIFT|CONTROL|ALT`; `saveString()` omits the modifier. A modifier bind on a base key suppresses plain binds on that key.

### Key bindings
- The user explicitly requires the **original default key binds** of this mod. Do not change them:
  `toggle V`, `open_cyberware K`, `defrag N`, `leeroy_dash LEFT ALT`, `kiroshi_scan R`, `kiroshi_zoom Z`, `scanner_mode CAPS LOCK`, `quickhack_upload F`, `capri_chat M`, `capri_radial ;`, `mech B`, `mech_inject H`, `mech_attack R`, `mech_eject J`, `mech_showdown Z`, `mech_vortex G`, `mech_dash Q`, `mech_meteor Y`, `mech_singularity U`, `mech_push X`, `mantis_toggle C`, `pls_fire [`.
- Conflicts should be resolved by rebinding other mods/vanilla in the profile's `options.txt`, not by changing this mod's defaults.
- Duplicate R/Z between Kiroshi/mech and mist/zoom/showdown is intentional.

### Network & gameplay
- Register payloads and server receivers in `ImplantInit`; always keep C2S handlers server-side and validate player/level state.
- Multiloader behavior: client-only classes are not loaded on a dedicated server (`fabric.mod.json` marks the client mixin config with `"environment": "client"`).
- Keep item/block/entity registrations in the common initializers (`Sandevistan`, `ImplantInit`) and client renderers only in `SandevistanClient`.

## Style & hygiene

- Java 21, official Mojang mappings, Gradle/Loom 1.10.5, Fabric API 0.116.19+1.21.1.
- Match surrounding formatting (many existing files use 3-space indentation; newer code uses 4 spaces — keep the local file's style).
- No debug probes, temporary test commands, log files, build outputs, `run/` artifacts, or plan files in the repository root.
- Do not add generated/vendor artifacts. `deferred-client/` and `docs/ui-port/` are intentional tracked reference/documentation content.
- Keep `README.MD`, `CLAUDE.MD` and `AGENT.MD` in the project root accurate when architecture or build steps change.
- Commit from the repo root (`F:\WORKSPACE\Sandeviston`) with a concise message describing the fix/feature. Never commit the built jar or `_decompiled-1.0.0/`.
