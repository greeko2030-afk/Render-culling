package com.greeko.renderculling.mixin;

import com.greeko.renderculling.util.OcclusionCuller;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderMixin {

    // Vanilla has already done frustum culling here; we only add occlusion culling.
    @Inject(method = "shouldRender", at = @At("RETURN"), cancellable = true)
    private <E extends Entity> void renderculling$occlusion(E entity, Frustum frustum, double x, double y, double z,
                                                            CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        // Players, visible name tags and glowing entities can be seen through walls.
        if (entity instanceof PlayerEntity || entity.shouldRenderName()
                || MinecraftClient.getInstance().hasOutline(entity)) return;

        Box box = entity.getVisibilityBoundingBox().expand(0.25);
        // Very large entities could show through gaps between our sample points.
        if (box.getLengthX() > 3 || box.getLengthY() > 3.5 || box.getLengthZ() > 3) return;

        if (OcclusionCuller.isHidden(entity, box)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void renderculling$hideLocalPlayer(Entity entity, double x, double y, double z, float yaw, float tickDelta,
                                               MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                                               CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (entity == client.player && client.options.getPerspective().isFirstPerson()
                && client.currentScreen == null) {
            ci.cancel();
        }
    }
}
