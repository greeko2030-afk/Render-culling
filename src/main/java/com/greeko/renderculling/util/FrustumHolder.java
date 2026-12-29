package com.greeko.renderculling.util;

import net.minecraft.client.render.Frustum;
import net.minecraft.util.math.Box;

public final class FrustumHolder {
    private static Frustum current;

    private FrustumHolder() {}

    public static void set(Frustum frustum) {
        current = frustum;
    }

    public static boolean isVisible(Box box) {
        return current == null || current.isVisible(box);
    }
}
