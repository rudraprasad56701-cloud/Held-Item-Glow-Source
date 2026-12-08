package com.zyphoplays.helditemglow;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Reconstructed from held-item-glow-1.0.0+mc1.21.11.jar (author: ZyphoPlays).
 */
public class GlowSettingsScreen extends Screen {
    private final Screen parent;

    public GlowSettingsScreen(Screen parent) {
        super(Component.literal("Held Item Glow"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = 36;

        this.addRenderableWidget(new AbstractSliderButton(
            cx - 100, y, 200, 20, Component.literal(""), HeldItemGlow.getIntensity() / 200.0
        ) {
            {
                this.updateMessage();
            }

            private int pct() {
                return (int) Math.round(this.value * 40.0) * 5;
            }

            @Override
            protected void updateMessage() {
                int p = this.pct();
                this.setMessage(Component.literal(p == 0 ? "Glow intensity: OFF" : "Glow intensity: " + p + "%"));
            }

            @Override
            protected void applyValue() {
                HeldItemGlow.setIntensity(this.pct());
            }
        });

        this.addRenderableWidget(Button.builder(onOffText(), button -> {
            HeldItemGlow.setEnabled(!HeldItemGlow.isEnabled());
            button.setMessage(onOffText());
        }).bounds(cx - 100, y + 24, 98, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Reset to 100%"), button -> {
            HeldItemGlow.setIntensity(100);
            this.init(this.width, this.height);
        }).bounds(cx + 2, y + 24, 98, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> this.onClose())
            .bounds(cx - 100, y + 48, 200, 20).build());
    }

    private static Component onOffText() {
        return Component.literal(HeldItemGlow.isEnabled() ? "Glow: ON" : "Glow: OFF");
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 18, -1);
        graphics.drawCenteredString(this.font, Component.literal("Hold an item to preview the glow"), this.width / 2, 110, -5197648);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.minecraft == null || this.minecraft.level == null) {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        HeldItemGlow.saveConfig();
        this.minecraft.setScreen(this.parent);
    }
}
