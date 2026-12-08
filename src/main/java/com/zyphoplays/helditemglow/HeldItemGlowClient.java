package com.zyphoplays.helditemglow;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Reconstructed from held-item-glow-1.0.0+mc1.21.11.jar (author: ZyphoPlays).
 */
public class HeldItemGlowClient implements ClientModInitializer {
    private static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath(HeldItemGlow.MOD_ID, "main")
        );
        openKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.held_item_glow.settings", GLFW.GLFW_KEY_G, category)
        );
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new GlowSettingsScreen(null));
                }
            }
        });
    }
}
