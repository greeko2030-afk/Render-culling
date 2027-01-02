package com.greeko.renderculling.util;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Reorders the quads of a vertex buffer in place so that quads facing the same way sit together. */
public final class FaceSorter {
    private static final float FLAT = 1.0e-4f;

    private FaceSorter() {}

    /**
     * @param vertices vertex data from its current position; each vertex starts with three float coordinates
     * @param stride   bytes per vertex
     */
    public static FaceRanges sort(ByteBuffer vertices, int vertexCount, int stride) {
        ByteBuffer data = vertices.slice().order(ByteOrder.nativeOrder());
        int quads = vertexCount / 4;
        int quadBytes = stride * 4;
        if (quads == 0 || data.remaining() < quads * quadBytes) return null;

        FaceRanges ranges = new FaceRanges();
        for (int b = 1; b < FaceRanges.BUCKETS; b++) {
            ranges.plane[b] = (b & 1) == 1 ? Float.MAX_VALUE : -Float.MAX_VALUE;
        }

        byte[] bucketOf = new byte[quads];
        float[][] p = new float[4][3];
        for (int q = 0; q < quads; q++) {
            for (int v = 0; v < 4; v++) {
                int offset = q * quadBytes + v * stride;
                for (int a = 0; a < 3; a++) p[v][a] = data.getFloat(offset + a * 4);
            }
            int bucket = classify(p);
            bucketOf[q] = (byte) bucket;
            ranges.count[bucket]++;
            if (bucket != 0) {
                float at = p[0][(bucket - 1) / 2];
                ranges.plane[bucket] = (bucket & 1) == 1
                        ? Math.min(ranges.plane[bucket], at)
                        : Math.max(ranges.plane[bucket], at);
            }
        }

        int[] next = new int[FaceRanges.BUCKETS];
        for (int b = 1; b < FaceRanges.BUCKETS; b++) {
            ranges.start[b] = ranges.start[b - 1] + ranges.count[b - 1];
            next[b] = ranges.start[b];
        }

        // Stable: quads keep their order inside a bucket, so overlays stay on top of their base face.
        byte[] copy = new byte[quads * quadBytes];
        data.get(0, copy);
        for (int q = 0; q < quads; q++) {
            data.put(next[bucketOf[q]]++ * quadBytes, copy, q * quadBytes, quadBytes);
        }
        return ranges;
    }

    /** Uses the winding order, the same thing the GPU uses to decide which side is the front. */
    private static int classify(float[][] p) {
        float ax = p[2][0] - p[0][0], ay = p[2][1] - p[0][1], az = p[2][2] - p[0][2];
        float bx = p[3][0] - p[1][0], by = p[3][1] - p[1][1], bz = p[3][2] - p[1][2];
        float[] normal = {ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx};

        for (int axis = 0; axis < 3; axis++) {
            if (!isFlat(p, axis) || Math.abs(normal[axis]) <= FLAT) continue;
            return 1 + axis * 2 + (normal[axis] > 0 ? 0 : 1);
        }
        return 0;
    }

    private static boolean isFlat(float[][] p, int axis) {
        for (int v = 1; v < 4; v++) {
            if (Math.abs(p[v][axis] - p[0][axis]) > FLAT) return false;
        }
        return true;
    }
}
