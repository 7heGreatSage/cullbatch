package dev.cullbatch.culling;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;

/**
 * Allocation-free 3D Amanatides-Woo DDA voxel ray tracer.
 * Returns true if the ray from (camX,camY,camZ) to (targetX,targetY,targetZ)
 * is completely blocked by an opaque full cube before reaching the target cell.
 */
public final class VoxelRayTracer {
    private VoxelRayTracer() {}

    public static boolean isLineBlocked(
            ClientWorld world,
            ChunkVisibilityCache cache,
            double startX, double startY, double startZ,
            double endX, double endY, double endZ,
            int maxSteps
    ) {
        int x = MathHelper.floor(startX);
        int y = MathHelper.floor(startY);
        int z = MathHelper.floor(startZ);

        int targetX = MathHelper.floor(endX);
        int targetY = MathHelper.floor(endY);
        int targetZ = MathHelper.floor(endZ);

        if (x == targetX && y == targetY && z == targetZ) {
            return false;
        }

        double dx = endX - startX;
        double dy = endY - startY;
        double dz = endZ - startZ;

        int stepX = dx > 0 ? 1 : (dx < 0 ? -1 : 0);
        int stepY = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        int stepZ = dz > 0 ? 1 : (dz < 0 ? -1 : 0);

        double tDeltaX = stepX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
        double tDeltaY = stepY == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
        double tDeltaZ = stepZ == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);

        double tMaxX = stepX > 0 ? (x + 1.0 - startX) * tDeltaX
                : (stepX < 0 ? (startX - x) * tDeltaX : Double.POSITIVE_INFINITY);
        double tMaxY = stepY > 0 ? (y + 1.0 - startY) * tDeltaY
                : (stepY < 0 ? (startY - y) * tDeltaY : Double.POSITIVE_INFINITY);
        double tMaxZ = stepZ > 0 ? (z + 1.0 - startZ) * tDeltaZ
                : (stepZ < 0 ? (startZ - z) * tDeltaZ : Double.POSITIVE_INFINITY);

        for (int i = 0; i < maxSteps; i++) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    x += stepX;
                    tMaxX += tDeltaX;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    y += stepY;
                    tMaxY += tDeltaY;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }

            if (x == targetX && y == targetY && z == targetZ) {
                return false;
            }

            if (cache.isOpaqueFullCube(world, x, y, z)) {
                return true;
            }
        }

        // Conservative fallback if ray step cap is reached
        return false;
    }
}
