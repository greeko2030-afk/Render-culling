package com.greeko.renderculling.mixin;

import com.greeko.renderculling.util.FaceData;
import com.greeko.renderculling.util.FaceRanges;
import com.greeko.renderculling.util.FaceSorter;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.chunk.BlockBufferAllocatorStorage;
import net.minecraft.client.render.chunk.ChunkRendererRegion;
import net.minecraft.client.render.chunk.SectionBuilder;
import net.minecraft.util.math.ChunkSectionPos;
import com.mojang.blaze3d.systems.VertexSorter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Runs on the chunk builder threads. Translucent layers are left alone: they are sorted by distance. */
@Mixin(SectionBuilder.class)
public class SectionBuilderMixin {

    @Inject(method = "build", at = @At("RETURN"))
    private void renderculling$groupFaces(ChunkSectionPos sectionPos, ChunkRendererRegion region,
                                          VertexSorter sorter, BlockBufferAllocatorStorage storage,
                                          CallbackInfoReturnable<SectionBuilder.RenderData> cir) {
        for (RenderLayer layer : new RenderLayer[]{
                RenderLayer.getSolid(), RenderLayer.getCutoutMipped(), RenderLayer.getCutout()}) {
            BuiltBuffer buffer = cir.getReturnValue().buffers.get(layer);
            if (buffer == null) continue;
            BuiltBuffer.DrawParameters parameters = buffer.getDrawParameters();
            if (parameters.mode() != VertexFormat.DrawMode.QUADS) continue;

            FaceRanges faces = FaceSorter.sort(buffer.getBuffer(), parameters.vertexCount(),
                    parameters.format().getVertexSizeByte());
            if (faces == null) continue;
            faces.setOrigin(sectionPos.getMinX(), sectionPos.getMinY(), sectionPos.getMinZ());
            ((FaceData) (Object) buffer).renderculling$setFaces(faces);
        }
    }
}
