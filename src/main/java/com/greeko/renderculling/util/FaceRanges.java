package com.greeko.renderculling.util;

/**
 * Quad ranges of one chunk section buffer, grouped by the direction each quad faces.
 * Bucket 0 holds quads that are not axis aligned (plants, slopes) and is always drawn.
 */
public final class FaceRanges {
    public static final int BUCKETS = 7; // other, +X, -X, +Y, -Y, +Z, -Z
    private static final float EPSILON = 0.01f;

    final int[] start = new int[BUCKETS];
    final int[] count = new int[BUCKETS];
    /** For +axis buckets the lowest face plane, for -axis buckets the highest one. */
    final float[] plane = new float[BUCKETS];
    private int originX, originY, originZ;

    public void setOrigin(int x, int y, int z) {
        originX = x;
        originY = y;
        originZ = z;
    }

    public interface RangeConsumer {
        void accept(int firstQuad, int quadCount);
    }

    /** Emits the quad ranges that can face the camera, merging ranges that touch. */
    public void forEachVisible(double cameraX, double cameraY, double cameraZ, RangeConsumer out) {
        double x = cameraX - originX, y = cameraY - originY, z = cameraZ - originZ;
        int first = 0, length = 0;
        for (int b = 0; b < BUCKETS; b++) {
            if (count[b] == 0 || !facesCamera(b, x, y, z)) continue;
            if (length > 0 && first + length == start[b]) {
                length += count[b];
            } else {
                if (length > 0) out.accept(first, length);
                first = start[b];
                length = count[b];
            }
        }
        if (length > 0) out.accept(first, length);
    }

    private boolean facesCamera(int bucket, double x, double y, double z) {
        return switch (bucket) {
            case 1 -> x > plane[1] - EPSILON;
            case 2 -> x < plane[2] + EPSILON;
            case 3 -> y > plane[3] - EPSILON;
            case 4 -> y < plane[4] + EPSILON;
            case 5 -> z > plane[5] - EPSILON;
            case 6 -> z < plane[6] + EPSILON;
            default -> true;
        };
    }
}
