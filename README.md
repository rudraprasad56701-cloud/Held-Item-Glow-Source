# Held Item Glow (Reconstructed Source)

A reconstructed, buildable Fabric mod source project recovered from the compiled mod JAR `held-item-glow-1.0.0+mc1.21.11.jar`.

> **Attribution Notice:** Created and maintained by **ZyphoPlays** (originally published under the author's previous handle `pixmyth` in `held-item-glow-1.0.0+mc1.21.11.jar`). The Java source files and Gradle build configuration in this repository were reconstructed from that compiled JAR and updated to the `ZyphoPlays` / `com.zyphoplays.helditemglow` identity.

## Overview

**Held Item Glow** is a client-side Minecraft Fabric mod that renders a soft, slightly whitened bloom glow around whatever item(s) you hold in first person—inspired by TAS Bedwars videos.

It works by capturing the first-person hand/item render pass into an offscreen `TextureTarget`, blurring it in multiple passes (`near` tight rim + `wide` soft bloom), and screen-blending the result onto the main framebuffer after world rendering completes.

## Features

- **First-Person Held Item Bloom:** Applies a dual-stage glow (tight rim + wide bloom) around held items in first person using a custom GLSL fragment shader (`glow_composite.fsh`) and Minecraft's `PostChain` / `FrameGraphBuilder` pipeline.
- **Adjustable Intensity (0%–200%):** Supports 40 preset intensity levels (`5%` to `200%` in `5%` increments, plus `0%` / OFF), controlled via an in-game slider or configuration file.
- **In-Game Settings Screen with Live Preview:** Press **`G`** (configurable in Minecraft Controls under *Held Item Glow*) to open `GlowSettingsScreen`. While in a world, the screen suppresses background dimming/blurring and does not pause the game so you can preview glow changes in real time.
- **Mod Menu Integration:** Exposes `GlowSettingsScreen` via `ModMenuApi` when [Mod Menu](https://modrinth.com/mod/modmenu) is installed.
- **Persistent Configuration:** Saves settings to `config/held_item_glow.properties`:
  - `enabled` (default: `true`)
  - `intensity` (default: `100`, snapped to multiples of 5 in `0..200`)
  - `glow_when_only_offhand_holds_item` (default: `false`)
- **Smart Rendering Guards:**
  - Automatically skips glow in third person, spectator mode, panoramic mode, when the HUD is hidden (`F1`), or when no qualifying item is held.
  - Detects Iris shader packs via reflection (`net.irisshaders.iris.api.v0.IrisApi`) and automatically disables the effect while an Iris shader pack is active.
  - Disables itself gracefully and logs an error if target creation or post-processing fails.

## Minecraft Compatibility

Declared in `fabric.mod.json`:

- **Minecraft:** `~1.21.11`
- **Fabric Loader:** `>=0.16.0`
- **Java:** `>=21` (compiled bytecode targets Java 21)
- **Environment:** Client-side only (`"environment": "client"`)

> **Version Note:** The original compiled JAR filename is `held-item-glow-1.0.0+mc1.21.11.jar`, whereas the `fabric.mod.json` embedded inside it declares `"version": "1.1.0"`. This project preserves `"version": "1.1.0"` in `fabric.mod.json` and `gradle.properties`.

## Installation (Compiled Mod)

1. Install **Fabric Loader** (`0.16.0` or newer, tested against `0.20.1`) for **Minecraft 1.21.11**.
2. Install **Fabric API** for Minecraft 1.21.11 (requires `fabric-key-binding-api-v1` and `fabric-lifecycle-events-v1`).
3. *(Optional)* Install **Mod Menu** to access the settings screen from the Mods list.
4. Place the compiled JAR (`build/libs/held-item-glow-1.1.0+mc1.21.11.jar`) into your `.minecraft/mods/` folder.

## Build Instructions

See [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md) for full details. Quick start on Windows:

```powershell
.\gradlew.bat build
```

> **Note:** Fabric Loom `1.19.7` (`net.fabricmc.fabric-loom-remap` `1.19-SNAPSHOT`) requires **Java 25** to run Gradle, while compiling the mod classes to **Java 21** bytecode (`options.release = 21`).

## Project Structure

```text
Held-Item-Glow-Source/
├── build.gradle
├── settings.gradle
├── gradle.properties
├── gradlew
├── gradlew.bat
├── gradle/
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
├── README.md
├── BUILD_INSTRUCTIONS.md
├── SOURCE_ANALYSIS.md
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── zyphoplays/
        │           └── helditemglow/
        │               ├── GlowSettingsScreen.java
        │               ├── HeldItemGlow.java
        │               ├── HeldItemGlowClient.java
        │               ├── ModMenuIntegration.java
        │               └── mixin/
        │                   ├── GameRendererMixin.java
        │                   └── ItemInHandRendererMixin.java
        └── resources/
            ├── fabric.mod.json
            ├── held_item_glow.mixins.json
            └── assets/
                └── held_item_glow/
                    ├── icon.png
                    ├── lang/
                    │   └── en_us.json
                    ├── post_effect/
                    │   └── glow_5.json ... glow_200.json (40 files)
                    └── shaders/
                        └── post/
                            └── glow_composite.fsh
```

## Dependencies

| Dependency | Purpose | Scope |
| --- | --- | --- |
| Minecraft `1.21.11` | Target game (Mojang official mappings) | Compile / Runtime |
| Fabric Loader `0.20.1` (`>=0.16.0`) | Mod loading & config directory API | `modImplementation` |
| Fabric API `0.141.7+1.21.11` | Keybinding & client tick events | `modImplementation` |
| Mod Menu `17.0.0` | Optional config screen integration | `modCompileOnly` |
| Iris API *(runtime reflection)* | Disables glow when shader packs are active | Optional runtime reflection |

## Credits and Attribution

- **Creator & Maintainer:** `ZyphoPlays` (formerly `pixmyth`)
- **Source Reconstruction:** Reconstructed from `held-item-glow-1.0.0+mc1.21.11.jar` using bytecode disassembly (`javap`), Mojang official mappings for Minecraft `1.21.11`, and the original bundled resources/shaders, then repackaged under `com.zyphoplays.helditemglow`.

## License

`fabric.mod.json` declares the mod license as **`MIT`**. No standalone `LICENSE` file was bundled inside the original compiled JAR.

## Known Limitations

- **Iris Shaders:** The mod intentionally disables the held-item glow whenever an Iris shader pack is active (`IrisApi.getInstance().isShaderPackInUse()`).
- **Offhand-Only Option Not in GUI:** The `glow_when_only_offhand_holds_item` setting is loaded and saved in `config/held_item_glow.properties`, but `GlowSettingsScreen` does not provide a button for it—it must be edited manually in the properties file.
- **Discrete 5% Intensity Steps:** Post-effect definitions are pre-generated JSON files (`glow_5.json` through `glow_200.json`), so intensity values are snapped to multiples of 5 between `0` and `200`.
- **Verification Scope:** The reconstructed project has been compiled, remapped with Fabric Loom, and verified at the JAR/bytecode level. Interactive in-game runtime testing in a launched Minecraft client was not performed in this environment.
