package com.greeko.renderculling.mixin;

import com.greeko.renderculling.util.FrustumHolder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class WorldRendererMixin {

    @Inject(method = "setupTerrain", at = @At("HEAD"))
    private void renderculling$captureFrustum(Camera camera, Frustum frustum, boolean hasForcedFrustum,
                                              boolean spectator, CallbackInfo ci) {
        FrustumHolder.set(frustum);
    }
}
