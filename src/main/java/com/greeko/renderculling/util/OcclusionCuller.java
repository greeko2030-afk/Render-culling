package com.greeko.renderculling.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Map;
import java.util.WeakHashMap;

/** CPU occlusion test: is a box completely hidden behind full opaque blocks? Render thread only. */
public final class OcclusionCuller {
    private static final double MIN_DISTANCE = 4.0;
    private static final double MAX_DISTANCE = 96.0;
    private static final long CACHE_NANOS = 50_000_000L; // 50 ms

    private record Result(boolean hidden, long time, Vec3d camera) {}

    private static final Map<Object, Result> CACHE = new WeakHashMap<>();

    private OcclusionCuller() {}

    public static boolean isHidden(Object key, Box box) {
        long now = System.nanoTime();
        Vec3d camera = MinecraftClient.getInstance().gameRenderer.getCamera().getPos();
        Result cached = CACHE.get(key);
        // A moved camera (fast flight, perspective switch) makes the old answer useless.
        if (cached != null && now - cached.time < CACHE_NANOS
                && cached.camera.squaredDistanceTo(camera) < 0.25 * 0.25) {
            return cached.hidden;
        }
        boolean hidden = compute(box);
        CACHE.put(key, new Result(hidden, now, camera));
        return hidden;
    }

    private static boolean compute(Box box) {
        MinecraftClient client = MinecraftClient.getInstance();
        World world = client.world;
        if (world == null) return false;

        Vec3d camera = client.gameRenderer.getCamera().getPos();
        Vec3d center = box.getCenter();
        double distance = camera.squaredDistanceTo(center);
        if (distance < MIN_DISTANCE * MIN_DISTANCE || distance > MAX_DISTANCE * MAX_DISTANCE) return false;

        BlockPos.Mutable pos = new BlockPos.Mutable();
        // Spectator camera inside a block: don't cull.
        pos.set(MathHelper.floor(camera.x), MathHelper.floor(camera.y), MathHelper.floor(camera.z));
        if (world.getBlockState(pos).isOpaqueFullCube(world, pos)) return false;

        if (canSee(world, camera, center, pos)) return false;
        for (int i = 0; i < 8; i++) {
            Vec3d corner = new Vec3d(
                    (i & 1) == 0 ? box.minX : box.maxX,
                    (i & 2) == 0 ? box.minY : box.maxY,
                    (i & 4) == 0 ? box.minZ : box.maxZ);
            if (canSee(world, camera, corner, pos)) return false;
        }
        // Face centres catch narrow gaps that only show the middle of one side.
        for (int i = 0; i < 6; i++) {
            Vec3d face = new Vec3d(
                    i == 0 ? box.minX : i == 1 ? box.maxX : center.x,
                    i == 2 ? box.minY : i == 3 ? box.maxY : center.y,
                    i == 4 ? box.minZ : i == 5 ? box.maxZ : center.z);
            if (canSee(world, camera, face, pos)) return false;
        }
        return true;
    }

    /** Walks every block cell between the two points (voxel traversal). */
    private static boolean canSee(World world, Vec3d from, Vec3d to, BlockPos.Mutable pos) {
        int x = MathHelper.floor(from.x), y = MathHelper.floor(from.y), z = MathHelper.floor(from.z);
        int endX = MathHelper.floor(to.x), endY = MathHelper.floor(to.y), endZ = MathHelper.floor(to.z);
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        int stepX = (int) Math.signum(dx), stepY = (int) Math.signum(dy), stepZ = (int) Math.signum(dz);

        double deltaX = stepX == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dx);
        double deltaY = stepY == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dy);
        double deltaZ = stepZ == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dz);
        double nextX = stepX == 0 ? Double.MAX_VALUE : deltaX * (stepX > 0 ? x + 1 - from.x : from.x - x);
        double nextY = stepY == 0 ? Double.MAX_VALUE : deltaY * (stepY > 0 ? y + 1 - from.y : from.y - y);
        double nextZ = stepZ == 0 ? Double.MAX_VALUE : deltaZ * (stepZ > 0 ? z + 1 - from.z : from.z - z);

        int steps = Math.abs(endX - x) + Math.abs(endY - y) + Math.abs(endZ - z);
        for (int i = 1; i < steps; i++) { // the target's own cell is never tested
            if (nextX < nextY && nextX < nextZ) {
                x += stepX;
                nextX += deltaX;
            } else if (nextY < nextZ) {
                y += stepY;
                nextY += deltaY;
            } else {
                z += stepZ;
                nextZ += deltaZ;
            }
            pos.set(x, y, z);
            if (world.getBlockState(pos).isOpaqueFullCube(world, pos)) return false;
        }
        return true;
    }
}
