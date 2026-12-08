package com.zyphoplays.helditemglow.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zyphoplays.helditemglow.HeldItemGlow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reconstructed from held-item-glow-1.0.0+mc1.21.11.jar (author: ZyphoPlays).
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    private static final String RENDER_HANDS =
        "renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V";

    @Unique
    private boolean heldItemGlow$captured;

    @Inject(method = RENDER_HANDS, at = @At("HEAD"))
    private void heldItemGlow$head(
        float partialTicks,
        PoseStack poseStack,
        SubmitNodeCollector submitNodeCollector,
        LocalPlayer player,
        int packedLight,
        CallbackInfo ci
    ) {
        this.heldItemGlow$captured = HeldItemGlow.beginHands(Minecraft.getInstance());
        if (this.heldItemGlow$captured) {
            poseStack.pushPose();
        }
    }

    @Inject(
        method = RENDER_HANDS,
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderAllFeatures()V"
        )
    )
    private void heldItemGlow$beforeFlush(
        float partialTicks,
        PoseStack poseStack,
        SubmitNodeCollector submitNodeCollector,
        LocalPlayer player,
        int packedLight,
        CallbackInfo ci
    ) {
        if (this.heldItemGlow$captured) {
            HeldItemGlow.redirectFlush();
        }
    }

    @Inject(method = RENDER_HANDS, at = @At("RETURN"))
    private void heldItemGlow$tail(
        float partialTicks,
        PoseStack poseStack,
        SubmitNodeCollector submitNodeCollector,
        LocalPlayer player,
        int packedLight,
        CallbackInfo ci
    ) {
        if (!this.heldItemGlow$captured) {
            return;
        }
        this.heldItemGlow$captured = false;
        if (!HeldItemGlow.endHands()) {
            return;
        }
        poseStack.popPose();
        HeldItemGlow.reentrant = true;
        try {
            ((ItemInHandRenderer) (Object) this).renderHandsWithItems(
                partialTicks, poseStack, submitNodeCollector, player, packedLight
            );
        } finally {
            HeldItemGlow.reentrant = false;
        }
    }
}
