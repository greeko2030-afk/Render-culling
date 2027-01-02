package com.greeko.renderculling.mixin;

import com.greeko.renderculling.util.FrustumHolder;
import com.greeko.renderculling.util.OcclusionCuller;
import net.minecraft.block.entity.BannerBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.PistonBlockEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityMixin {

    @Inject(method = "render(Lnet/minecraft/block/entity/BlockEntity;FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;)V",
            at = @At("HEAD"), cancellable = true)
    private void renderculling$cull(BlockEntity blockEntity, float tickDelta, MatrixStack matrices,
                                    VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
        if (!blockEntity.hasWorld()) return;

        BlockEntityRenderer<BlockEntity> renderer =
                ((BlockEntityRenderDispatcher) (Object) this).get(blockEntity);
        // Beacon beams and similar draw far outside their own block: leave them alone.
        if (renderer == null || renderer.rendersOutsideBoundingBox(blockEntity)) return;

        Box box = new Box(blockEntity.getPos()).expand(0.5); // double chests, signs, etc.
        if (blockEntity instanceof BannerBlockEntity) {
            box = box.stretch(0, 1, 0); // standing banners are about two blocks tall
        } else if (blockEntity instanceof PistonBlockEntity) {
            box = box.expand(0.5); // the moving block is drawn up to a block away
        }
        if (!FrustumHolder.isVisible(box) || OcclusionCuller.isHidden(blockEntity, box)) {
            ci.cancel();
        }
    }
}
