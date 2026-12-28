<div align="center">

# PNG'sCyberPunk — Sandevistan

**A Cyberpunk 2077 & Cyberpunk: Edgerunners cyberware mod, ported to Minecraft 1.21.1 (Fabric / Java 21).**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62b47a?style=for-the-badge&logo=minecraft&logoColor=white)](https://www.minecraft.net/)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-DBB69C?style=for-the-badge)](https://fabricmc.net/)
[![NeoForge](https://img.shields.io/badge/NeoForge-via%20Connector-orange?style=for-the-badge)](https://sinytra.org/)
[![Java](https://img.shields.io/badge/Java-21-red?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![License](https://img.shields.io/badge/License-CC0--1.0-lightgrey?style=for-the-badge)](sandevistan-fabric-1.21.1/src/main/resources/LICENSE_sandevistan)

</div>

---

## Overview

**PNG'sCyberPunk** is a comprehensive cyberware mod inspired by *Cyberpunk 2077* and *Cyberpunk: Edgerunners*. Install implants through a holographic Cyberware UI, slow down time with the Sandevistan, upload quickhacks with a Cyberdeck, deploy Mantis Blades, Gorilla Arms and a Monowire, scan the world with Kiroshi Optics, and pilot a full combat mech suit.

The original mod targeted **Minecraft 26.2 / Java 25**. This repository contains a complete port to **Minecraft 1.21.1 / Java 21** built on **Fabric**, with compatibility work for **NeoForge + Sinytra Connector**.

> **Credits:** the original mod was created by **smi7i** and **Pngeshni**. See [Credits](#-credits).

> 🎬 **Original showcase video:** [PNG'sCyberPunk on YouTube](https://www.youtube.com/watch?v=pWLvHe---bQ&t=3s)

---

## Screenshots

| Cyberware UI | Skills — Reflex | Skills — Body |
| :---: | :---: | :---: |
| ![Cyberware UI](sandevistan-fabric-1.21.1/docs/ui-port/cyberware.png) | ![Skills — Reflex](sandevistan-fabric-1.21.1/docs/ui-port/skills-reflex.png) | ![Skills — Body](sandevistan-fabric-1.21.1/docs/ui-port/skills-body.png) |

| Skills — Intelligence | Skills — Technical | Creative Implants Tab |
| :---: | :---: | :---: |
| ![Skills — Intelligence](sandevistan-fabric-1.21.1/docs/ui-port/skills-intelligence.png) | ![Skills — Tech](sandevistan-fabric-1.21.1/docs/ui-port/skills-tech.png) | ![Creative Implants](sandevistan-fabric-1.21.1/docs/ui-port/creative-implants.png) |

---

## Features

### Core cyberware
- **Holographic Cyberware UI & perk tree** — install, swap and inspect implants, manage cyberware capacity and spend skill points.
- **Sandevistan** — time dilation with afterimage trails, speed and attack-speed boosts, cooldown HUD, and the experimental *David's Sandevistan* with cyberpsychosis build-up.
- **Cyberdecks & quickhacks** — scanner mode, RAM system, quickhack selection/upload (Short Circuit, Overheat, Contagion, Cyberpsychosis and more) and world-space FX.
- **Arms cyberware** — Mantis Blades (physical / thermal / electric), Gorilla Arms (charge & power slam), Monowire (whip, sweep, elemental variants), and the Projectile Launch System.
- **Leg cyberware** — Fortified Ankles (charge jump, fall protection) and the Leeroy Ligament System (dash).
- **Kiroshi Optics** — pulse scan, optical zoom, threat highlighting, wallhack-style target detection and priority target tracking.
- **Skin & utility implants** — armor, deflection, immunoblocker, nano plating, cognitive mesh and more.

### World & progression
- **Ripperdoc table & NPC** — upgrade and craft cyberware with tiered components.
- **Cyberware loot, attachments, perks and advancement integration** — cyberware capacity, attunement, upgrades and perk effects wired into vanilla gameplay.
- **Arasaka, Maelstrom and Cyberpsycho enemies** — custom mobs with arm implants, ranged/melee abilities and boss bars.
- **Capri companion** — holographic desktop-pet overlay, dialogue, radar, waypoints and a `/capri` command bridge (offline fallback; optional Ollama AI).
- **Mech suit** — summon, pilot and fight with a full mech: dash, vortex, meteor, singularity, magnet push, inject, showdown, eject and a cockpit/life/cutscene HUD.
- **Creative tab** — dedicated cyberware tab with a custom-styled button and pagination-safe NeoForge rendering.
- **Custom items, blocks, entities, recipes, sounds, music discs and resources** — all converted to 1.21.1 data formats.

### Server / client model
- Common registries, items, blocks, entities, attachments, payloads, server logic and **14 server mixins** live in `src/main`.
- Client UI, HUD, rendering, input, effects and **24 client mixins** live in `src/client` and are marked `environment: client`.
- No common class imports `net.minecraft.client.*` or `com.smi7i.sandevistan.client.*`, so the mod loads on a dedicated server.

---

## Default Key Bindings

The original key layout of the mod is preserved. All keys can be changed in **Options → Controls → Key Binds** under the *Sandevistan* category.

| Action | Default key | Action | Default key |
| --- | :---: | --- | :---: |
| Sandevistan (hold) | `V` | Summon mech suit | `B` |
| Open Cyberware Implants | `K` | Mech: attack | `R` |
| Memory defragmentation | `N` | Mech: eject (fatal, hold) | `J` |
| Leeroy Ligament: Dash | `Left Alt` | Mech: one last showdown | `Z` |
| Kiroshi: Scan | `R` | Mech: vortex | `G` |
| Kiroshi: Optical zoom | `Z` | Mech: dash | `Q` |
| Scanner / Quickhack Mode | `Caps Lock` | Mech: meteor (hold) | `Y` |
| Cyberdeck: Upload Quickhack | `F` | Mech: singularity | `U` |
| Capri: Quick Chat | `M` | Mech: magnet | `X` |
| Capri: Radar Radial Menu | `;` | Mech: inject from syringes | `H` |
| Arms Cyberware: Deploy / Stow | `C` | Projectile Launch System: Fire / Charge | `[` |

> **Tip:** on NeoForge, conflicting key binds from other mods can be moved to `KEY:SHIFT`, `KEY:CONTROL` or `KEY:ALT` combinations in `options.txt`. The mod's own defaults are intentionally kept at their original keys.

---

## Installation

### Requirements

| Component | Version |
| --- | --- |
| Minecraft | **1.21.1** |
| Java | **21** |
| Fabric Loader | **≥ 0.16.10** (built against 0.20.1) |
| Fabric API | **0.116.x for 1.21.1** |

Release jar: **`sandevistan-1.21.1-1.0.0-ED4.jar`**

### Fabric (client or server)

1. Install Fabric Loader for Minecraft 1.21.1.
2. Put `sandevistan-1.21.1-1.0.0-ED4.jar` and **Fabric API** into the `mods/` folder.
3. Launch the game (or start the server).

### NeoForge (client or server) via Sinytra Connector

Tested on the client with:

- **NeoForge 21.1.259**
- **Sinytra Connector 2.0.0-beta.17**
- **Forgified Fabric API 0.116.15**

1. Install NeoForge 21.1.x for Minecraft 1.21.1.
2. Put **Sinytra Connector**, **Forgified Fabric API** and `sandevistan-1.21.1-1.0.0-ED4.jar` into `mods/`.
3. Delete the Connector cache entry for the mod after updating the jar:
   `.cache/connector/sandevistan-1.21.1-1.0.0-ED4_mapped_moj_1.21.1.jar*`
4. Start the game.

> NeoForge servers need the same Connector + Forgified Fabric API stack. Fabric dedicated servers need only Fabric API.

### Multiplayer

- Install the mod on **both server and client** for full functionality (networking payloads, UI, HUD, abilities and effects).
- The dedicated server entrypoints and mixins are server-safe; the client-only source set and client mixin config are not loaded on a dedicated server.

---

## Building from Source

The port lives in [`sandevistan-fabric-1.21.1/`](sandevistan-fabric-1.21.1/).

```powershell
cd sandevistan-fabric-1.21.1

$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
.\gradlew.bat build
.\gradlew.bat runClient
.\gradlew.bat runServer
```

The remapped jar is produced at:

```text
sandevistan-fabric-1.21.1/build/libs/sandevistan-1.0.0-ED4.jar
```

Optional resource sanity check (Python 3):

```powershell
python tools/check_res.py
```

### Toolchain

- Gradle **8.13** (wrapper), Fabric Loom **1.10.5**
- Minecraft **1.21.1**, official Mojang mappings
- Fabric Loader **0.20.1**, Fabric API **0.116.19+1.21.1**
- Java **21**, `splitEnvironmentSourceSets()`

---

## Project Layout

```text
Sandeviston/
├── README.MD                         # This file
├── CLAUDE.MD                         # Instructions for Claude Code / AI agents
├── AGENT.MD                          # General agent playbook and guardrails
├── LICENSE                           # Repository license
├── sandevistan-1.21.1-1.0.0-ED4.jar      # Built release jar (local only, not committed)
├── _decompiled-1.0.0/                # Decompiled original 26.2 mod (local reference only, not committed)
└── sandevistan-fabric-1.21.1/        # Fabric 1.21.1 Gradle project
    ├── src/main/                     # Common/server code, registries, data & assets
    ├── src/client/                   # Client code, UI, HUD, rendering, client mixins
    ├── deferred-client/              # Archived 26.2 client sources awaiting native rewrite
    ├── docs/ui-port/                 # UI screenshots
    ├── tools/                        # Resource conversion / validation helpers
    ├── build.gradle
    └── gradle.properties
```

> The built jar and the decompiled original sources are kept out of the Git repository; build the jar from source or download it from the Releases page.

---

## Compatibility & Known Notes

- **Fabric 1.21.1** is the primary target and the reference platform for development.
- **NeoForge + Connector** compatibility required specific design choices:
  - 26.2 API shims live under `com.smi7i.sandevistan.shim.*` instead of `net.minecraft.*` / `net.fabricmc.*`.
  - `@Accessor` interfaces were replaced with duck interfaces plus class mixins (`SlotMixin`, `AbstractContainerScreenMixin`).
  - The Fabric key-conflict mixin is a no-op on NeoForge so `KeyModifier` combinations (`R+Shift`, `F+Control`, etc.) work correctly.
  - Creative tab row/page handling uses the shadowed `getTabY(tab)` sign and a page-visibility flag instead of client-only reflection.
- **Simplified 26.2 rendering:** the original 26.2 render-state extraction architecture (`extract*`, `AvatarRenderState`, `SubmitNodeCollector`, custom `RenderPipeline` builders) has no direct 1.21.1 equivalent. Some original client renderers/layers are kept in `deferred-client/` while native 1.21.1 replacements are used in game; gameplay, particles, payloads and the mech renderer work natively.
- **Mod integrations:** optional ModMenu / EMF integrations from 26.2 are disabled because those APIs are not available in this 1.21.1 dependency set.
- **Performance and exhaustive testing:** all implants, edge cases, multiplayer sessions and performance under heavy modpacks are not exhaustively tested. Report issues with a `latest.log` and reproduction steps.

---

## Verification

- `gradlew build` — `BUILD SUCCESSFUL`, jar ≈ 35.4 MB.
- `python tools/check_res.py` — `RESULT: OK`.
- Real Fabric 1.21.1 dev client launched into a singleplayer world, all HUD/effect modules enabled, no mod runtime exceptions.
- Fabric dedicated server (`gradlew runServer`) — server boots to `Done`, then stops cleanly.
- NeoForge creative inventory: custom cyberware tab and **IMPLANTS** button render correctly with NeoForge pagination.
- NeoForge player testing with ~100 mods: original key binds restored; conflicting binds of other mods moved to SHIFT/CONTROL/ALT combinations.

---

## Credits

### Original mod

| | |
| --- | --- |
| **Mod** | PNG'sCyberPunk (Sandevistan) |
| **Original authors** | **smi7i**, **Pngeshni** |
| **Original target** | Minecraft 26.2 / Java 25 |
| **Original showcase** | [YouTube — PNG'sCyberPunk](https://www.youtube.com/watch?v=pWLvHe---bQ&t=3s) |
| **License** | CC0-1.0 — see [`LICENSE_sandevistan`](sandevistan-fabric-1.21.1/src/main/resources/LICENSE_sandevistan) |

Thank you to **smi7i** and **Pngeshni** for creating and releasing the original mod and its assets. This port exists only because of their work. The decompiled original sources are kept locally in `_decompiled-1.0.0/` for reference and attribution (not committed to this repository).

### Port & tooling

- **Fabric 1.21.1 port** — community port maintained in this repository.
- Thanks to the **Fabric**, **Fabric API**, **NeoForge**, **Sinytra Connector** and **Forgified Fabric API** teams for their loaders, APIs and compatibility tooling.
- Thanks to the Minecraft modding community for mappings, documentation and testing feedback.

### Disclaimer

*Cyberpunk 2077* and *Cyberpunk: Edgerunners* are works of their respective rights holders (CD PROJEKT RED and Studio Trigger / Netflix). This is an unofficial, non-commercial fan mod and is not affiliated with or endorsed by them.

---

## License

The original mod and its assets are released under **CC0 1.0 Universal** (public domain dedication) — see [`LICENSE_sandevistan`](sandevistan-fabric-1.21.1/src/main/resources/LICENSE_sandevistan). The port code in this repository is released under the **MIT License** — see [`LICENSE`](LICENSE).

<div align="center">

**Made with ❤️ for Night City — and for everyone who still hears the Sandevistan hum.**

</div>
