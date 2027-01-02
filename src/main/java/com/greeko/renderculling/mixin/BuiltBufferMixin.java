package com.greeko.renderculling.mixin;

import com.greeko.renderculling.util.FaceData;
import com.greeko.renderculling.util.FaceRanges;
import net.minecraft.client.render.BuiltBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BuiltBuffer.class)
public class BuiltBufferMixin implements FaceData {
    @Unique
    private FaceRanges renderculling$faces;

    @Override
    public FaceRanges renderculling$getFaces() {
        return renderculling$faces;
    }

    @Override
    public void renderculling$setFaces(FaceRanges faces) {
        renderculling$faces = faces;
    }
}
