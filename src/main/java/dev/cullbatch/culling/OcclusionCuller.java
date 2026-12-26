package dev.cullbatch.culling;

import dev.cullbatch.CullBatchConfig;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Coordinates hierarchical section-cached DDA occlusion queries for
 * mobs/entities, item frames, chests, and tile entities.
 */
public final class OcclusionCuller {
    private static final ChunkVisibilityCache CACHE = new ChunkVisibilityCache();

    private static double camX, camY, camZ;
    private static double lastCamX, lastCamY, lastCamZ;
    private static boolean hasCamera = false;

    private static int entitiesChecked = 0;
    private static int entitiesCulled = 0;
    private static int blockEntitiesChecked = 0;
    private static int blockEntitiesCulled = 0;

    private OcclusionCuller() {}

    public static void beginFrame(Camera camera, ClientWorld world) {
        if (camera == null || world == null) {
            hasCamera = false;
            return;
        }
        Vec3d pos = camera.getCameraPos();
        camX = pos.x;
        camY = pos.y;
        camZ = pos.z;

        double movedSq = (camX - lastCamX) * (camX - lastCamX)
                + (camY - lastCamY) * (camY - lastCamY)
                + (camZ - lastCamZ) * (camZ - lastCamZ);
        boolean jumped = !hasCamera || movedSq > 0.25;
        if (jumped) {
            lastCamX = camX;
            lastCamY = camY;
            lastCamZ = camZ;
        }

        hasCamera = true;
        entitiesChecked = 0;
        entitiesCulled = 0;
        blockEntitiesChecked = 0;
        blockEntitiesCulled = 0;
        CACHE.beginFrame(world.getTime(), jumped);
    }

    public static void clearCache() {
        CACHE.clearAll();
        hasCamera = false;
    }

    public static boolean isEntityVisible(Entity entity) {
        CullBatchConfig cfg = CullBatchConfig.get();
        if (!cfg.occlusionCullingEnabled || !hasCamera) return true;

        boolean isItemFrame = entity instanceof ItemFrameEntity;
        if (isItemFrame && !cfg.cullItemFrames) return true;
        if (!isItemFrame && !cfg.cullEntities) return true;

        MinecraftClient client = MinecraftClient.getInstance();
        ClientWorld world = client.world;
        if (world == null || entity == client.player || entity == client.getCameraEntity()) {
            return true;
        }

        // Never cull glowing entities so outline silhouettes stay intact
        if (entity.isGlowing()) {
            return true;
        }

        int entityId = entity.getId();
        byte cached = CACHE.getEntityState(entityId);
        if (ChunkVisibilityCache.isKnown(cached)) {
            return ChunkVisibilityCache.isVisible(cached);
        }

        entitiesChecked++;
        Box box = entity.getBoundingBox();
        double distSq = box.getCenter().squaredDistanceTo(camX, camY, camZ);
        if (distSq <= cfg.minCullDistance * cfg.minCullDistance || distSq > cfg.maxRayDistance * cfg.maxRayDistance) {
            CACHE.putEntityState(entityId, true);
            return true;
        }

        boolean visible = isBoxVisible(world, box, cfg.sampleMargin, cfg.maxRaySteps);
        if (!visible) {
            entitiesCulled++;
        }
        CACHE.putEntityState(entityId, visible);
        return visible;
    }

    public static boolean isBlockEntityVisible(BlockEntity blockEntity) {
        CullBatchConfig cfg = CullBatchConfig.get();
        if (!cfg.occlusionCullingEnabled || !cfg.cullBlockEntities || !hasCamera) return true;

        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null) return true;

        BlockPos pos = blockEntity.getPos();
        long packed = pos.asLong();
        byte cached = CACHE.getBlockEntityState(packed);
        if (ChunkVisibilityCache.isKnown(cached)) {
            return ChunkVisibilityCache.isVisible(cached);
        }

        blockEntitiesChecked++;
        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.5;
        double cz = pos.getZ() + 0.5;
        double dx = cx - camX;
        double dy = cy - camY;
        double dz = cz - camZ;
        double distSq = dx * dx + dy * dy + dz * dz;

        if (distSq <= cfg.minCullDistance * cfg.minCullDistance || distSq > cfg.maxRayDistance * cfg.maxRayDistance) {
            CACHE.putBlockEntityState(packed, true);
            return true;
        }

        Box box = new Box(
                pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0, pos.getY() + 1.0, pos.getZ() + 1.0
        );
        boolean visible = isBoxVisible(world, box, cfg.sampleMargin, cfg.maxRaySteps);
        if (!visible) {
            blockEntitiesCulled++;
        }
        CACHE.putBlockEntityState(packed, visible);
        return visible;
    }

    private static boolean isBoxVisible(ClientWorld world, Box box, double margin, int maxSteps) {
        double minX = box.minX - margin;
        double minY = box.minY - margin;
        double minZ = box.minZ - margin;
        double maxX = box.maxX + margin;
        double maxY = box.maxY + margin;
        double maxZ = box.maxZ + margin;

        double midX = (minX + maxX) * 0.5;
        double midY = (minY + maxY) * 0.5;
        double midZ = (minZ + maxZ) * 0.5;

        // Fast path: center ray first
        if (!VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, midX, midY, midZ, maxSteps)) {
            return true;
        }

        // Check all 8 bounding-box corners; short-circuit on the first unoccluded sample
        if (!VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, minX, maxY, minZ, maxSteps)) return true;
        if (!VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, maxX, maxY, minZ, maxSteps)) return true;
        if (!VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, minX, maxY, maxZ, maxSteps)) return true;
        if (!VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, maxX, maxY, maxZ, maxSteps)) return true;
        if (!VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, minX, minY, minZ, maxSteps)) return true;
        if (!VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, maxX, minY, minZ, maxSteps)) return true;
        if (!VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, minX, minY, maxZ, maxSteps)) return true;
        return !VoxelRayTracer.isLineBlocked(world, CACHE, camX, camY, camZ, maxX, minY, maxZ, maxSteps);
    }

    public static int getEntitiesChecked() {
        return entitiesChecked;
    }

    public static int getEntitiesCulled() {
        return entitiesCulled;
    }

    public static int getBlockEntitiesChecked() {
        return blockEntitiesChecked;
    }

    public static int getBlockEntitiesCulled() {
        return blockEntitiesCulled;
    }
}
