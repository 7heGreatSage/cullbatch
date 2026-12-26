package dev.cullbatch.culling;

import it.unimi.dsi.fastutil.ints.Int2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;

/**
 * Hierarchical 16x16x16 section occupancy + per-frame entity/block-entity visibility cache.
 * Zero per-voxel object allocation on the hot path.
 */
public final class ChunkVisibilityCache {
    private static final byte STATE_UNKNOWN = 0;
    private static final byte STATE_VISIBLE = 1;
    private static final byte STATE_OCCLUDED = 2;

    // 4096 bits = 64 longs per 16x16x16 section (1 = opaque full cube, 0 = transparent/air)
    private static final class SectionOccupancy {
        final long[] opaqueBits = new long[64];
        boolean empty = true;
        boolean full = true;
    }

    private final Long2ObjectOpenHashMap<SectionOccupancy> sections = new Long2ObjectOpenHashMap<>();
    private final Int2ByteOpenHashMap entityCache = new Int2ByteOpenHashMap();
    private final Long2ByteOpenHashMap blockEntityCache = new Long2ByteOpenHashMap();
    private final BlockPos.Mutable scratchPos = new BlockPos.Mutable();

    private long frameId = 0;

    public ChunkVisibilityCache() {
        entityCache.defaultReturnValue(STATE_UNKNOWN);
        blockEntityCache.defaultReturnValue(STATE_UNKNOWN);
    }

    public void beginFrame(long currentWorldTime, boolean cameraMovedSignificantly) {
        frameId++;
        entityCache.clear();
        blockEntityCache.clear();
        // Rebuild section occupancy every few frames or if camera jumped to keep world edits fresh
        if (cameraMovedSignificantly || (frameId & 7L) == 0L) {
            sections.clear();
        }
    }

    public void clearAll() {
        sections.clear();
        entityCache.clear();
        blockEntityCache.clear();
    }

    public boolean isOpaqueFullCube(ClientWorld world, int x, int y, int z) {
        if (y < world.getBottomY() || y >= world.getTopYInclusive()) {
            return false;
        }
        int sx = ChunkSectionPos.getSectionCoord(x);
        int sy = ChunkSectionPos.getSectionCoord(y);
        int sz = ChunkSectionPos.getSectionCoord(z);
        long sectionKey = ChunkSectionPos.asLong(sx, sy, sz);

        SectionOccupancy occ = sections.get(sectionKey);
        if (occ == null) {
            occ = buildSection(world, sx, sy, sz);
            sections.put(sectionKey, occ);
        }

        if (occ.empty) return false;
        if (occ.full) return true;

        int lx = x & 15;
        int ly = y & 15;
        int lz = z & 15;
        int index = (ly << 8) | (lz << 4) | lx;
        return (occ.opaqueBits[index >>> 6] & (1L << (index & 63))) != 0L;
    }

    private SectionOccupancy buildSection(ClientWorld world, int sx, int sy, int sz) {
        SectionOccupancy occ = new SectionOccupancy();
        if (!world.isChunkLoaded(sx, sz)) {
            occ.full = false;
            return occ;
        }
        int baseX = sx << 4;
        int baseY = sy << 4;
        int baseZ = sz << 4;

        boolean anyOpaque = false;
        boolean allOpaque = true;

        for (int ly = 0; ly < 16; ly++) {
            int wy = baseY + ly;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                for (int lx = 0; lx < 16; lx++) {
                    int wx = baseX + lx;
                    scratchPos.set(wx, wy, wz);
                    BlockState state = world.getBlockState(scratchPos);
                    if (state.isOpaqueFullCube()) {
                        int index = (ly << 8) | (lz << 4) | lx;
                        occ.opaqueBits[index >>> 6] |= (1L << (index & 63));
                        anyOpaque = true;
                    } else {
                        allOpaque = false;
                    }
                }
            }
        }
        occ.empty = !anyOpaque;
        occ.full = allOpaque;
        return occ;
    }

    public byte getEntityState(int entityId) {
        return entityCache.get(entityId);
    }

    public void putEntityState(int entityId, boolean visible) {
        entityCache.put(entityId, visible ? STATE_VISIBLE : STATE_OCCLUDED);
    }

    public byte getBlockEntityState(long packedPos) {
        return blockEntityCache.get(packedPos);
    }

    public void putBlockEntityState(long packedPos, boolean visible) {
        blockEntityCache.put(packedPos, visible ? STATE_VISIBLE : STATE_OCCLUDED);
    }

    public static boolean isKnown(byte state) {
        return state != STATE_UNKNOWN;
    }

    public static boolean isVisible(byte state) {
        return state == STATE_VISIBLE;
    }
}
