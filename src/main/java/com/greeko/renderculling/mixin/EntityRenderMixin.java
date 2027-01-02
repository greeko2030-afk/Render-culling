package com.greeko.renderculling.mixin;

import com.greeko.renderculling.util.OcclusionCuller;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Leashable;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.mob.GuardianEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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
                || MinecraftClient.getInstance().hasOutline(entity)
                || renderculling$drawsOutsideBox(entity)) return;

        Box box = entity.getVisibilityBoundingBox().expand(0.25);
        // Very large entities could show through gaps between our sample points.
        if (box.getLengthX() > 3 || box.getLengthY() > 3.5 || box.getLengthZ() > 3) return;

        if (OcclusionCuller.isHidden(entity, box)) {
            cir.setReturnValue(false);
        }
    }

    // Beams, leashes, fishing lines etc. can be visible while the entity itself is not.
    @Unique
    private static boolean renderculling$drawsOutsideBox(Entity entity) {
        return entity.ignoreCameraFrustum // lightning and others vanilla never culls
                || entity instanceof DisplayEntity
                || entity instanceof FishingBobberEntity
                || entity instanceof EndCrystalEntity crystal && crystal.getBeamTarget() != null
                || entity instanceof GuardianEntity guardian && guardian.hasBeamTarget()
                || entity instanceof Leashable leashable && leashable.getLeashHolder() != null;
    }
}
