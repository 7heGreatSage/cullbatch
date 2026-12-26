# CullBatch (Fabric 1.21.11)

Two lightweight client-side rendering hooks packaged as a single Fabric mod for **Minecraft 1.21.11**.

## Hooks

1. **Ray-traced / Hierarchical Occlusion Culling** (`dev.cullbatch.culling`)
   - Maintains a 16×16×16 section occupancy bitset cache (`ChunkVisibilityCache`) alongside per-frame entity and block-entity visibility caches.
   - Performs zero-allocation 3D Amanatides–Woo DDA ray traversal (`VoxelRayTracer`) against opaque full cubes from the camera to the target's center and 8 AABB corners, short-circuiting on the first visible ray.
   - Skips rendering occluded mobs, item frames, chests, and tile entities via `EntityRenderManagerMixin` and `BlockEntityRenderManagerMixin`.
   - Always renders close-range targets (`minCullDistance`), glowing entities, and the local player/camera entity.

2. **Immediate-Mode Batcher** (`dev.cullbatch.batching`)
   - Classifies compatible immediate-mode `RenderLayer` submissions into `TEXT`, `HUD`, `HITBOX_LINE`, `PARTICLE`, and `HOLOGRAM` buckets.
   - Intercepts `VertexConsumerProvider.Immediate#draw(RenderLayer)` to defer redundant layer flushes during the active render phase and coalesce them into a consolidated flush in `WorldRendererMixin`.

## Target Versions

- **Minecraft**: `1.21.11`
- **Fabric Loader**: `0.18.4`
- **Fabric API**: `0.141.7+1.21.11`
- **Yarn Mappings**: `1.21.11+build.6`
- **Fabric Loom**: `1.14-SNAPSHOT`
- **Java**: `21`

## Controls & Config

- **F7**: Toggle occlusion culling
- **F8**: Toggle immediate-mode batcher
- Config file: `.minecraft/config/cullbatch.json`

## Build Locally

```bash
gradle build
```

(Requires Java 21 and internet access to resolve Minecraft/Fabric Maven dependencies. If you use a Gradle wrapper, run `./gradlew build` after generating it with `gradle wrapper`.)

Compiled JAR will appear in `build/libs/cullbatch-1.0.0.jar`.

## Note on 1.21.11 Mixin Selectors

Because Minecraft 1.21.11 uses the separated extraction/render-state pipeline (`WorldRenderState`, `BlockEntityRenderManager#getRenderState`, `EntityRenderManager#shouldRender`, `OrderedRenderCommandQueue`), double-check `Layer` names in `BatchLayerKey` if you pair this with heavy custom shader packs (e.g., Iris) or debug-line mods.
