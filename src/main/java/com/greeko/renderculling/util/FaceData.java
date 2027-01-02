package com.greeko.renderculling.util;

/** Added by mixin to BuiltBuffer, to carry face ranges from the chunk builder to the upload. */
public interface FaceData {
    FaceRanges renderculling$getFaces();

    void renderculling$setFaces(FaceRanges faces);
}
