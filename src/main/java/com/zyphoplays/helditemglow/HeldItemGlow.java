package com.zyphoplays.helditemglow;

import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;

/**
 * Reconstructed from held-item-glow-1.0.0+mc1.21.11.jar (author: ZyphoPlays).
 */
public final class HeldItemGlow {
    public static final Logger LOG = LoggerFactory.getLogger("HeldItemGlow");
    public static final String MOD_ID = "held_item_glow";

    private static final Identifier MAIN_ID = PostChain.MAIN_TARGET_ID;
    private static final Identifier GLOW_ID = Identifier.fromNamespaceAndPath(MOD_ID, "glow");
    private static final Set<Identifier> EXTERNAL = Set.of(MAIN_ID, GLOW_ID);

    public static boolean reentrant;

    private static RenderTarget glow;
    private static CrossFrameResourcePool pool;
    private static boolean pending;
    private static boolean broken;
    private static boolean loggedFirstFrame;

    private static boolean enabled = true;
    private static boolean offhandOnly = false;
    private static int intensity = 100;

    private static boolean capturing;
    private static GpuTextureView oldColor;
    private static GpuTextureView oldDepth;

    private static Method irisInUse;
    private static Object irisApi;
    private static boolean irisChecked;

    static {
        loadConfig();
    }

    private HeldItemGlow() {
    }

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("held_item_glow.properties");
    }

    private static void loadConfig() {
        Path file = configFile();
        Properties props = new Properties();
        try {
            if (Files.exists(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    props.load(in);
                }
            }
        } catch (IOException e) {
            LOG.warn("Could not read {}", file, e);
        }
        enabled = Boolean.parseBoolean(props.getProperty("enabled", "true"));
        offhandOnly = Boolean.parseBoolean(props.getProperty("glow_when_only_offhand_holds_item", "false"));
        try {
            intensity = snap(Integer.parseInt(props.getProperty("intensity", "100").trim()));
        } catch (NumberFormatException e) {
            intensity = 100;
        }
        saveConfig();
    }

    public static void saveConfig() {
        Properties props = new Properties();
        props.setProperty("enabled", Boolean.toString(enabled));
        props.setProperty("intensity", Integer.toString(intensity));
        props.setProperty("glow_when_only_offhand_holds_item", Boolean.toString(offhandOnly));
        try (OutputStream out = Files.newOutputStream(configFile())) {
            props.store(out, "Held Item Glow. intensity = 0..200 (percent). Change it in game with the G key or Mod Menu > Held Item Glow > config.");
        } catch (IOException e) {
            LOG.warn("Could not write {}", configFile(), e);
        }
    }

    private static int snap(int value) {
        return Math.max(0, Math.min(200, Math.round(value / 5.0f) * 5));
    }

    public static int getIntensity() {
        return intensity;
    }

    public static void setIntensity(int value) {
        intensity = snap(value);
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean shouldGlow(Minecraft mc) {
        if (!enabled || intensity <= 0 || broken || reentrant) {
            return false;
        }
        if (mc.gameRenderer == null || mc.gameRenderer.isPanoramicMode()) {
            return false;
        }
        if (!mc.options.getCameraType().isFirstPerson()) {
            return false;
        }
        if (mc.options.hideGui) {
            return false;
        }
        if (mc.gameMode == null || mc.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return false;
        }
        LocalPlayer player = mc.player;
        if (player == null) {
            return false;
        }
        boolean hasMain = !player.getMainHandItem().isEmpty();
        boolean hasOff = !player.getOffhandItem().isEmpty();
        if (!hasMain && (!hasOff || !offhandOnly)) {
            return false;
        }
        return !irisShadersActive();
    }

    public static boolean beginHands(Minecraft mc) {
        if (capturing || !shouldGlow(mc)) {
            return false;
        }
        RenderTarget main = mc.getMainRenderTarget();
        int width = main.width;
        int height = main.height;
        if (width <= 0 || height <= 0) {
            return false;
        }
        try {
            if (glow == null) {
                glow = new TextureTarget("held_item_glow", width, height, true);
            } else if (glow.width != width || glow.height != height) {
                glow.resize(width, height);
            }
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.clearColorAndDepthTextures(glow.getColorTexture(), 0, glow.getDepthTexture(), 1.0);
        } catch (Throwable t) {
            fail("preparing the glow target", t);
            return false;
        }
        capturing = true;
        return true;
    }

    public static void redirectFlush() {
        if (!capturing) {
            return;
        }
        oldColor = RenderSystem.outputColorTextureOverride;
        oldDepth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = glow.getColorTextureView();
        RenderSystem.outputDepthTextureOverride = glow.getDepthTextureView();
    }

    public static boolean endHands() {
        if (!capturing) {
            return false;
        }
        capturing = false;
        RenderSystem.outputColorTextureOverride = oldColor;
        RenderSystem.outputDepthTextureOverride = oldDepth;
        oldColor = null;
        oldDepth = null;
        pending = true;
        return true;
    }

    @SuppressWarnings("unchecked")
    public static void composite(Minecraft mc) {
        if (!pending) {
            return;
        }
        pending = false;
        if (broken || glow == null) {
            return;
        }
        try {
            PostChain chain = mc.getShaderManager().getPostChain(
                Identifier.fromNamespaceAndPath(MOD_ID, "glow_" + intensity),
                EXTERNAL
            );
            if (chain == null) {
                fail("loading the glow post effect", null);
                return;
            }
            RenderTarget main = mc.getMainRenderTarget();
            if (pool == null) {
                pool = new CrossFrameResourcePool(3);
            }
            FrameGraphBuilder frame = new FrameGraphBuilder();
            ResourceHandle<RenderTarget>[] handles = new ResourceHandle[] {
                frame.importExternal("main", main),
                frame.importExternal("held_item_glow", glow)
            };
            PostChain.TargetBundle targets = new PostChain.TargetBundle() {
                @Override
                public void replace(Identifier id, ResourceHandle<RenderTarget> handle) {
                    if (id.equals(MAIN_ID)) {
                        handles[0] = handle;
                    } else if (id.equals(GLOW_ID)) {
                        handles[1] = handle;
                    }
                }

                @Override
                public ResourceHandle<RenderTarget> get(Identifier id) {
                    if (id.equals(MAIN_ID)) {
                        return handles[0];
                    }
                    if (id.equals(GLOW_ID)) {
                        return handles[1];
                    }
                    return null;
                }
            };
            chain.addToFrame(frame, main.width, main.height, targets);
            frame.execute(pool);
            pool.endFrame();
            if (!loggedFirstFrame) {
                loggedFirstFrame = true;
                LOG.info("[Held Item Glow] Glow is working (first frame drawn at {}x{}).", main.width, main.height);
            }
        } catch (Throwable t) {
            fail("drawing the glow", t);
        }
    }

    private static void fail(String what, Throwable t) {
        broken = true;
        LOG.error("[Held Item Glow] Disabled after an error while {}.", what, t);
    }

    private static boolean irisShadersActive() {
        if (!irisChecked) {
            irisChecked = true;
            try {
                Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = apiClass.getMethod("getInstance").invoke(null);
                irisInUse = apiClass.getMethod("isShaderPackInUse");
            } catch (Throwable t) {
                irisApi = null;
            }
        }
        if (irisApi == null) {
            return false;
        }
        try {
            return (Boolean) irisInUse.invoke(irisApi);
        } catch (Throwable t) {
            return false;
        }
    }
}
