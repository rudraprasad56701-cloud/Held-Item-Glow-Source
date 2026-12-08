# Source & JAR Analysis: Held Item Glow

This document records the complete technical analysis of the original compiled JAR `held-item-glow-1.0.0+mc1.21.11.jar` (53,543 bytes) and documents how the source code project was reconstructed and verified.

---

## 1. Original JAR Inventory

The original archive `held-item-glow-1.0.0+mc1.21.11.jar` contains **52 file entries** (excluding directory entries):

### Metadata & Config Files
- `META-INF/MANIFEST.MF` — `Manifest-Version: 1.0`
- `fabric.mod.json` — Fabric mod descriptor
- `held_item_glow.mixins.json` — SpongePowered Mixin configuration

### Compiled `.class` Files (8 classes total, Java 21 / classfile major version 65)
1. `com/pixmyth/helditemglow/HeldItemGlow.class` (9,786 bytes)
2. `com/pixmyth/helditemglow/HeldItemGlow$1.class` (1,280 bytes) — anonymous `PostChain.TargetBundle`
3. `com/pixmyth/helditemglow/HeldItemGlowClient.class` (2,354 bytes)
4. `com/pixmyth/helditemglow/GlowSettingsScreen.class` (3,741 bytes)
5. `com/pixmyth/helditemglow/GlowSettingsScreen$1.class` (1,669 bytes) — anonymous `AbstractSliderButton`
6. `com/pixmyth/helditemglow/ModMenuIntegration.class` (1,095 bytes)
7. `com/pixmyth/helditemglow/mixin/GameRendererMixin.class` (1,031 bytes)
8. `com/pixmyth/helditemglow/mixin/ItemInHandRendererMixin.class` (2,036 bytes)

### Assets & Shaders (43 asset files)
- `assets/held_item_glow/icon.png` — Mod icon
- `assets/held_item_glow/lang/en_us.json` — English localization for keybind & category
- `assets/held_item_glow/shaders/post/glow_composite.fsh` — GLSL `#version 330` fragment shader
- `assets/held_item_glow/post_effect/glow_5.json` through `glow_200.json` (40 files in steps of 5)

---

## 2. Metadata & Mapping Observations

### `fabric.mod.json`
- **Mod ID:** `held_item_glow`
- **Declared Version:** `1.1.0` *(Note: differs from the JAR filename `1.0.0+mc1.21.11`)*
- **Name:** `Held Item Glow`
- **Author / Maintainer:** `ZyphoPlays` *(updated from original handle `pixmyth` in the source JAR)*
- **License:** `MIT`
- **Environment:** `client`
- **Entrypoints (repackaged):**
  - `client`: `com.zyphoplays.helditemglow.HeldItemGlowClient` *(originally `com.pixmyth.helditemglow.HeldItemGlowClient`)*
  - `modmenu`: `com.zyphoplays.helditemglow.ModMenuIntegration` *(originally `com.pixmyth.helditemglow.ModMenuIntegration`)*
- **Dependencies:**
  - `fabricloader`: `>=0.16.0`
  - `minecraft`: `~1.21.11`
  - `java`: `>=21`
  - `fabric-key-binding-api-v1`: `*`
  - `fabric-lifecycle-events-v1`: `*`
- **Suggests:**
  - `modmenu`: `*`

### `held_item_glow.mixins.json`
- `required`: `true`, `minVersion`: `"0.8"`
- `package`: `"com.zyphoplays.helditemglow.mixin"` *(originally `"com.pixmyth.helditemglow.mixin"`)*
- `compatibilityLevel`: `"JAVA_21"`
- `client`: `["GameRendererMixin", "ItemInHandRendererMixin"]`
- `injectors`: `{ "defaultRequire": 1 }`
- **No refmap file:** Compiled mixin classes contain remapped intermediary names directly in `@Mixin`, `@Shadow`, and `@Inject` annotations with `remap = false`. This is standard output of modern Fabric Loom (`1.19.x`) when building with `net.fabricmc.fabric-loom-remap` and `loom.officialMojangMappings()`.

### Mappings Resolution
All intermediary symbols (`class_*`, `method_*`, `field_*`) observed in `javap -v -p -c` disassembly were resolved 1:1 against the official Mojang mappings layered onto intermediary for Minecraft `1.21.11` (`mappings.tiny`).

---

## 3. Reconstructed Classes & Responsibilities

*(Reconstructed under package `com.zyphoplays.helditemglow` for creator `ZyphoPlays`; the original JAR used `com.pixmyth.helditemglow`.)*

### `com.zyphoplays.helditemglow.HeldItemGlow`
Core static state, configuration manager, and rendering controller:
- **Constants & State:**
  - `MOD_ID = "held_item_glow"`, `LOG = LoggerFactory.getLogger("HeldItemGlow")`
  - `MAIN_ID = PostChain.MAIN_TARGET_ID`, `GLOW_ID = Identifier.fromNamespaceAndPath(MOD_ID, "glow")`, `EXTERNAL = Set.of(MAIN_ID, GLOW_ID)`
  - State flags: `reentrant`, `capturing`, `pending`, `broken`, `loggedFirstFrame`
  - Config fields: `enabled` (`true`), `offhandOnly` (`false`), `intensity` (`100`)
  - Offscreen rendering resources: `RenderTarget glow`, `CrossFrameResourcePool pool`, saved `GpuTextureView oldColor` / `oldDepth`
- **Configuration (`loadConfig` / `saveConfig`):**
  - Reads/writes `config/held_item_glow.properties` via `FabricLoader.getInstance().getConfigDir()`.
  - Parses `enabled`, `glow_when_only_offhand_holds_item`, and `intensity` (snapped via `snap(int)` to multiples of 5 clamped to `[0, 200]`).
- **Rendering Conditions (`shouldGlow(Minecraft)`):**
  - Requires `enabled`, `intensity > 0`, `!broken`, `!reentrant`.
  - Checks `!mc.gameRenderer.isPanoramicMode()`, `mc.options.getCameraType().isFirstPerson()`, `!mc.options.hideGui`, `mc.gameMode.getPlayerMode() != GameType.SPECTATOR`, non-null `mc.player`.
  - Checks held items: `main = !player.getMainHandItem().isEmpty()`, `off = !player.getOffhandItem().isEmpty()`; requires `main || (off && offhandOnly)`.
  - Calls `irisShadersActive()` (lazy reflection on `net.irisshaders.iris.api.v0.IrisApi`) and returns `!irisShadersActive()`.
- **Capture & Composite Lifecycle:**
  - `beginHands(Minecraft)`: Creates or resizes `TextureTarget("held_item_glow", width, height, true)` to match `mc.getMainRenderTarget()`, clears color (`0`) and depth (`1.0`) via `RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(...)`, sets `capturing = true`.
  - `redirectFlush()`: Saves `RenderSystem.outputColorTextureOverride` and `RenderSystem.outputDepthTextureOverride`, and redirects them to `glow.getColorTextureView()` and `glow.getDepthTextureView()`.
  - `endHands()`: Restores `RenderSystem.outputColorTextureOverride` and `outputDepthTextureOverride`, clears saved views, sets `capturing = false` and `pending = true`.
  - `composite(Minecraft)`: Loads `PostChain` `"held_item_glow:glow_<intensity>"` from `mc.getShaderManager().getPostChain(..., EXTERNAL)`, creates a `CrossFrameResourcePool(3)` if needed, imports `"main"` and `"held_item_glow"` into a `FrameGraphBuilder`, binds them via an anonymous `PostChain.TargetBundle` (`HeldItemGlow$1`), executes the frame graph, ends the pool frame, and logs the first successful draw at `{width}x{height}`.
  - Any `Throwable` during target prep or compositing triggers `fail(String, Throwable)`, permanently setting `broken = true` for the session.

### `com.zyphoplays.helditemglow.mixin.ItemInHandRendererMixin`
Targets `net.minecraft.client.renderer.ItemInHandRenderer`:
- `heldItemGlow$head` (`@At("HEAD")` on `renderHandsWithItems`): Calls `HeldItemGlow.beginHands(Minecraft.getInstance())`; if true, saves state in `@Unique boolean heldItemGlow$captured` and calls `poseStack.pushPose()`.
- `heldItemGlow$beforeFlush` (`@At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderAllFeatures()V")`): If `heldItemGlow$captured`, calls `HeldItemGlow.redirectFlush()` right before features flush, capturing the rendered hand/item into the offscreen `glow` target.
- `heldItemGlow$tail` (`@At("RETURN")`): If `heldItemGlow$captured`, resets it, calls `HeldItemGlow.endHands()`, pops the `PoseStack`, sets `HeldItemGlow.reentrant = true`, and re-invokes `renderHandsWithItems(...)` inside a `try/finally` so the real hands/items still render normally onto the main framebuffer.

### `com.zyphoplays.helditemglow.mixin.GameRendererMixin`
Targets `net.minecraft.client.renderer.GameRenderer`:
- Shadows `@Final private Minecraft minecraft`.
- `heldItemGlow$afterLevel` (`@At("RETURN")` on `renderLevel(DeltaTracker)`): Invokes `HeldItemGlow.composite(this.minecraft)` to composite the captured held-item glow onto `minecraft:main` before HUD/GUI rendering.

### `com.zyphoplays.helditemglow.HeldItemGlowClient`
Implements `ClientModInitializer`:
- Registers `KeyMapping.Category` (`held_item_glow:main`) and `KeyMapping` (`"key.held_item_glow.settings"`, default key `GLFW.GLFW_KEY_G` / `71`).
- Registers a `ClientTickEvents.END_CLIENT_TICK` listener that opens `new GlowSettingsScreen(null)` when `openKey.consumeClick()` fires and `client.screen == null`.

### `com.zyphoplays.helditemglow.GlowSettingsScreen`
Extends `net.minecraft.client.gui.screens.Screen`:
- Holds `private final Screen parent`.
- Builds an anonymous `AbstractSliderButton` (`GlowSettingsScreen$1`) mapping `[0.0, 1.0]` to `0..200` in steps of 5 (`Math.round(this.value * 40.0) * 5`), displaying `"Glow intensity: OFF"` at `0` or `"Glow intensity: <p>%"`.
- Builds toggle button (`"Glow: ON"` / `"Glow: OFF"`), `"Reset to 100%"` button (calling `HeldItemGlow.setIntensity(100); this.init(this.width, this.height);`), and `"Done"` button (`this.onClose()`).
- Draws title (`-1` white) and `"Hold an item to preview the glow"` (`-5197648` / `0xFFB0B0B0`).
- Overrides `renderBackground` to only render the default background when `minecraft == null || minecraft.level == null` (allowing live preview in-game), and overrides `isPauseScreen()` to return `false`.
- Saves config via `HeldItemGlow.saveConfig()` and returns to `parent` in `onClose()`.

### `com.zyphoplays.helditemglow.ModMenuIntegration`
Implements `com.terraformersmc.modmenu.api.ModMenuApi`:
- Returns `GlowSettingsScreen::new` from `getModConfigScreenFactory()`.

---

## 4. Shader & Post-Effect Pipeline

Every `assets/held_item_glow/post_effect/glow_<N>.json` (for `N = 5, 10, ..., 200`) defines 4 intermediate targets (`blur_a`, `blur_b`, `near`, `swap`) and 8 passes:
1. Horizontal `minecraft:post/box_blur` (`Radius = 5.0`) on `held_item_glow:glow` -> `blur_a`
2. Vertical `minecraft:post/box_blur` (`Radius = 5.0`) on `blur_a` -> `near`
3. Horizontal `minecraft:post/box_blur` (`Radius = 12.0`) on `near` -> `blur_a`
4. Vertical `minecraft:post/box_blur` (`Radius = 12.0`) on `blur_a` -> `blur_b`
5. Horizontal `minecraft:post/box_blur` (`Radius = 22.0`) on `blur_b` -> `blur_a`
6. Vertical `minecraft:post/box_blur` (`Radius = 22.0`) on `blur_a` -> `blur_b`
7. Custom composite shader `held_item_glow:post/glow_composite` combining `minecraft:main` (`Main`), `near` (`Near`), `blur_b` (`Wide`), and unblurred `held_item_glow:glow` (`Mask`) -> `swap` with `GlowConfig` uniforms:
   - `Intensity`: `N / 100.0` (`0.05` .. `2.0`)
   - `Whiten`: `0.6`
   - `NearStrength`: `0.75`
   - `WideStrength`: `0.85`
   - `Spread`: `3.2`
   - `CoreBoost`: `0.12`
8. `minecraft:post/blit` copying `swap` back to `minecraft:main`.

In `glow_composite.fsh`:
- `tintOf(vec4 c)` un-premultiplies `c.rgb / c.a`, enforces a minimum brightness floor (`max(t, vec3(0.25))`) so dark items still glow, and mixes toward white by `Whiten` (`0.6`).
- `keep = 1.0 - mask * (1.0 - CoreBoost)` attenuates glow over the item silhouette itself while retaining `CoreBoost` (`0.12`).
- Screen-blends `add` onto `base.rgb`: `1.0 - (1.0 - base.rgb) * (1.0 - add)`.

---

## 5. Build & Verification Results

- **Gradle Build (`gradle build`):** Succeeded (`BUILD SUCCESSFUL`).
- **Produced Artifacts:**
  - `build/libs/held-item-glow-1.1.0+mc1.21.11.jar` (56,358 bytes)
  - `build/libs/held-item-glow-1.1.0+mc1.21.11-sources.jar` (48,690 bytes)
- **JAR Entry Verification:** Verified via `jar tf` that the remapped output JAR contains all 52 expected files (all 8 `.class` files, `fabric.mod.json`, `held_item_glow.mixins.json`, `icon.png`, `en_us.json`, `glow_composite.fsh`, and all 40 `post_effect/glow_*.json` files).
- **Mixin Remapping Verification:** Verified via `javap -v` on the remapped JAR that Loom 1.19.7 correctly remapped `GameRendererMixin` (`net/minecraft/class_757`, `field_4015`, `method_3188(Lnet/minecraft/class_9779;)V`) and `ItemInHandRendererMixin` (`net/minecraft/class_759`, `method_22976(...)`, `Lnet/minecraft/class_11684;method_73002()V`) to match the original JAR's intermediary targets.
- **Unverified at Runtime:** Launching a full Minecraft 1.21.11 client to visually test rendering, keybinding input, Mod Menu UI, and Iris shader interaction was not executed in this workspace.
