package com.zyphoplays.helditemglow;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Reconstructed from held-item-glow-1.0.0+mc1.21.11.jar (author: ZyphoPlays).
 */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return GlowSettingsScreen::new;
    }
}
