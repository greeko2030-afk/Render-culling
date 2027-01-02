package com.greeko.renderculling.mixin;

import com.greeko.renderculling.util.FaceData;
import com.greeko.renderculling.util.FaceRanges;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws only the face groups of a chunk section that point towards the camera. */
@Mixin(VertexBuffer.class)
public class VertexBufferMixin {
    @Shadow
    private RenderSystem.ShapeIndexBuffer sharedSequentialIndexBuffer;
    @Shadow
    private VertexFormat.DrawMode drawMode;

    @Unique
    private FaceRanges renderculling$faces;

    @Inject(method = "upload", at = @At("HEAD"))
    private void renderculling$takeFaces(BuiltBuffer data, CallbackInfo ci) {
        // Also clears old ranges when the buffer is reused for something else.
        renderculling$faces = ((FaceData) (Object) data).renderculling$getFaces();
    }

    @Inject(method = "draw()V", at = @At("HEAD"), cancellable = true)
    private void renderculling$drawVisibleFaces(CallbackInfo ci) {
        if (renderculling$faces == null || sharedSequentialIndexBuffer == null
                || drawMode != VertexFormat.DrawMode.QUADS) return;

        boolean shorts = sharedSequentialIndexBuffer.getIndexType() == VertexFormat.IndexType.SHORT;
        int type = shorts ? GL11.GL_UNSIGNED_SHORT : GL11.GL_UNSIGNED_INT;
        long bytesPerQuad = 6L * (shorts ? 2 : 4); // two triangles per quad

        Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        renderculling$faces.forEachVisible(camera.x, camera.y, camera.z, (first, count) ->
                GL11.glDrawElements(GL11.GL_TRIANGLES, count * 6, type, first * bytesPerQuad));
        ci.cancel();
    }
}
