# AGENT.MD

Operating guide for AI agents working on the **PNG'sCyberPunk — Sandevistan** Fabric 1.21.1 port.

## Mission

Maintain and improve a working Minecraft 1.21.1 / Java 21 port of the original Cyberpunk 2077 & Edgerunners cyberware mod by **smi7i** and **Pngeshni** (CC0-1.0). The mod must work on **Fabric** and through **NeoForge 21.1.x + Sinytra Connector + Forgified Fabric API**, on both client and dedicated server.

## Repository map

| Path | Purpose |
| --- | --- |
| `README.MD` | User-facing overview, features, key binds, install/build instructions, credits |
| `CLAUDE.MD` | Project-specific rules and architecture constraints for AI coding assistants |
| `AGENT.MD` | This playbook |
| `sandevistan-fabric-1.21.1/` | Gradle project (source, resources, docs, tools) |
| `sandevistan-fabric-1.21.1/src/main/` | Common/server code, registries, payloads, resources, 14 server mixins |
| `sandevistan-fabric-1.21.1/src/client/` | Client UI, HUD, rendering, input, 24 client mixins |
| `sandevistan-fabric-1.21.1/deferred-client/` | Archived 26.2 client sources awaiting native rewrite — do not compile/delete |
| `sandevistan-fabric-1.21.1/docs/ui-port/` | UI screenshots referenced by the README |
| `sandevistan-fabric-1.21.1/tools/` | Resource conversion and validation helpers |
| `_decompiled-1.0.0/` | Decompiled original mod — read-only local reference, **not committed** |
| `sandevistan-1.21.1-1.0.0.jar` | Built release jar (local only, **not committed**) |

Commits go in the project git repository at `F:\WORKSPACE\Sandeviston` (remote `origin` = `https://github.com/JaNKaCoder/Sandevistan-Port`, branch `main`), not in the parent `F:\WORKSPACE` repo. Never commit the built jar or `_decompiled-1.0.0/`; `.gitignore` excludes them.

## Environment

- OS: Windows, PowerShell.
- JDK: `C:\Program Files\Java\jdk-21` (`JAVA_HOME` must be set for Gradle).
- Build tool: Gradle wrapper 8.13, Fabric Loom 1.10.5, official Mojang mappings.
- Local test profile: `F:\Astralrinth\profiles\huynya` (NeoForge 21.1.259, Connector 2.0.0-beta.17, Forgified Fabric API 0.116.15, ~100 mods).

## Commands

```powershell
# Build
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
cd F:\WORKSPACE\Sandeviston\sandevistan-fabric-1.21.1
.\gradlew.bat build --console=plain

# Resource sanity check
python tools\check_res.py

# Dev runs (optional; these create/consume run/ artifacts)
.\gradlew.bat runClient
.\gradlew.bat runServer
```

Build output: `build/libs/sandevistan-1.0.0.jar`.

## Deploying a tested build

1. `gradlew build` must succeed.
2. Copy the jar to the root release path and the test profile:
   - `F:\WORKSPACE\Sandeviston\sandevistan-1.21.1-1.0.0.jar`
   - `F:\Astralrinth\profiles\huynya\mods\sandevistan-1.21.1-1.0.0.jar`
3. Delete the Connector mapped-jar cache:
   `.cache\connector\sandevistan-1.21.1-1.0.0_mapped_moj_1.21.1.jar*`
4. Compute and report the SHA256 of the deployed jar.
5. Do not leave probe/test files in `run/` or the project root.

## Workflow

1. **Read before editing.** Inspect the relevant source file, related mixin/config, and the decompiled original in `_decompiled-1.0.0` when porting behavior.
2. **Identify the layer.** Decide whether the change belongs in common (`src/main`), client (`src/client`), resource/data files, or compatibility shims.
3. **Make the smallest correct change.** Match existing style and patterns; avoid broad refactors.
4. **Check platform rules** (below).
5. **Build and verify.** Run `gradlew build`, fix warnings/errors, run `tools/check_res.py` when resources changed.
6. **Test when gameplay/rendering changes** — use dev client/server or the user's live profile; clean test artifacts afterward.
7. **Commit in the project repo** (`F:\WORKSPACE\Sandeviston`) with a clear one-line summary; report commit hash, jar SHA256 and any user-facing key/behavior changes.

## Non-negotiable constraints

- **No client references in `src/main`:** no `net.minecraft.client.*`, no `com.smi7i.sandevistan.client.*`. Client mixins stay in `sandevistan.client.mixins.json` with `"environment": "client"`.
- **Original key binds stay:** `V`, `K`, `N`, `Left Alt`, `R`, `Z`, `Caps Lock`, `F`, `M`, `;`, `B`, `H`, `R`, `J`, `Z`, `G`, `Q`, `Y`, `U`, `X`, `C`, `[`. Resolve conflicts by rebinding other mods/vanilla in `options.txt`.
- **Connector compatibility:**
  - Shims live in `com.smi7i.sandevistan.shim.*`.
  - No `@Accessor`; use duck interfaces + class mixins with `@Shadow`.
  - Duck interfaces must not live in the mixin package.
  - `KeyMappingConflictMixin` is a no-op on NeoForge (detect via `KeyMapping` field `keyModifier`); Fabric still needs it.
  - Creative cyberware tab row detection uses `getTabY(tab) < 0`; redraw the selected tab only if rendered on the current NeoForge page.
- **Client-safe server code:** guard with `instanceof ServerLevel` before casting any `level()` or using server-only APIs. `Entity.hurt` can run on the client via `ClientboundDamageEventPacket`.
- **License/credits:** CC0-1.0; keep `LICENSE_sandevistan` and credit `smi7i` and `Pngeshni`.
- **No garbage:** no plans, logs, build outputs, `run/` contents, probe classes, scratch scripts or generated graph data committed/kept. Keep only intentional tracked assets (`deferred-client/`, `docs/ui-port/`, `tools/check_res.py`, `tools/convert_res.py`).

## Verification checklist

- [ ] `gradlew build` → `BUILD SUCCESSFUL`.
- [ ] No unresolved compile errors or new mixin errors in logs.
- [ ] Common code has no client imports.
- [ ] New mixins are registered in the correct mixin config and target classes exist on both Fabric and NeoForge.
- [ ] Server logic guarded from client-side calls.
- [ ] Key defaults unchanged.
- [ ] Deployed jar copied to root + profile and Connector cache cleared (if delivering a build).
- [ ] SHA256 + commit hash reported.
- [ ] Temporary files and `run/` probes cleaned up.

## Common pitfalls

| Symptom | Likely cause / fix |
| --- | --- |
| `ClassNotFoundException: net.minecraft.client.gui.GuiGraphicsExtractor` under Connector | Shim classes placed under `net.minecraft.*`; move to `com.smi7i.sandevistan.shim.*` |
| Mixin crash on NeoForge about accessor field | `@Accessor` interface; replace with duck interface + class mixin `@Shadow` |
| Modifier keys (`R+Shift`, etc.) broken / other mods' keys ignored on NeoForge | `KeyMappingConflictMixin` cancelled dispatch; ensure NeoForge detection returns early |
| Creative cyberware tab drawn on wrong side / cyan bar in wrong place | Using static `tab.row()` instead of `getTabY(tab)` sign |
| Creative tab reappears on every page | Redrawing selected tab without checking `selectedTabDrawn` |
| `ClientLevel cannot be cast to ServerLevel` on damage packet | Unguarded `(ServerLevel)this.level()` in `hurt()`; add `instanceof ServerLevel` check and return `super.hurt` on client |
| Connector loads stale code after replacing jar | Delete `.cache\connector\sandevistan-*.jar*` |
| Key conflict after adding mods | Rebind the conflicting mod in `options.txt` to `key:SHIFT/CONTROL/ALT`, never change this mod's defaults |

## Communication

- The user tests live in a large NeoForge modpack and writes in Russian; keep reports short, structured by bullets, and state exactly what changed, where the jar was copied, the SHA256, and the commit hash.
- If a build cannot be verified live, say what was verified (build, resource check, dedicated server boot, etc.) and what still needs a live test.
