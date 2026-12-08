package dev.huskuraft.effortless.screen.clipboard;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.huskuraft.effortless.building.clipboard.BlockData;
import dev.huskuraft.effortless.building.clipboard.Snapshot;
import dev.huskuraft.universal.api.core.BlockEntity;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.math.Vector3f;
import dev.huskuraft.universal.api.math.Vector3i;
import dev.huskuraft.universal.api.renderer.Mesh;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.effortless.renderer.opertaion.BlockRenderLayers;

// what a snapshot widget draws, worked out once per snapshot instead of on every frame
final class StructureSnapshotPreview {

    private static final int MAX_CACHED = 16;
    private static final double PROJECTION = Math.sin(Math.PI / 4);

    private static final Map<Key, StructureSnapshotPreview> CACHE = new LinkedHashMap<>(MAX_CACHED, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, StructureSnapshotPreview> eldest) {
            if (size() > MAX_CACHED) {
                eldest.getValue().close();
                return true;
            }
            return false;
        }
    };

    private final Snapshot snapshot;
    private final Vector3d center;
    private final double minX;
    private final double maxX;
    private final double minY;
    private final double maxY;
    private final List<BlockData> blockEntities = new ArrayList<>();
    private final List<BlockEntity> blockEntityInstances = new ArrayList<>();
    private Mesh mesh;

    private StructureSnapshotPreview(Snapshot snapshot) {
        this.snapshot = snapshot;
        this.center = snapshot.getCenter();
        var minX = 0d;
        var maxX = 0d;
        var minY = 0d;
        var maxY = 0d;
        var first = true;
        for (var blockData : snapshot.blockData()) {
            var offset = blockData.blockPosition().getCenter().sub(center);
            var x = (offset.x() - offset.z()) * 0.8;
            var y = (offset.x() - offset.z()) * PROJECTION * 0.8 + offset.y();
            minX = first ? x : Math.min(minX, x);
            maxX = first ? x : Math.max(maxX, x);
            minY = first ? y : Math.min(minY, y);
            maxY = first ? y : Math.max(maxY, y);
            first = false;
            if (blockData.entityTag() != null && blockData.blockState() != null) {
                var blockEntity = blockData.blockEntity();
                if (blockEntity != null) {
                    blockEntities.add(blockData);
                    blockEntityInstances.add(blockEntity);
                }
            }
        }
        this.minX = minX - 1.5;
        this.maxX = maxX + 1.5;
        this.minY = minY - 1.5;
        this.maxY = maxY + 1.5;
    }

    static StructureSnapshotPreview of(Snapshot snapshot) {
        return CACHE.computeIfAbsent(new Key(snapshot), key -> new StructureSnapshotPreview(snapshot));
    }

    void render(Renderer renderer, World world, Vector3i offset, int width, int height) {
        var layer = BlockRenderLayers.block(0xFFFFFFFF);
        if (mesh == null) {
            mesh = renderer.bakeMesh(layer, meshRenderer -> {
                for (var blockData : snapshot.blockData()) {
                    if (blockData.blockState() != null) {
                        meshRenderer.pushPose();
                        meshRenderer.translate(blockData.blockPosition().x(), blockData.blockPosition().y(), blockData.blockPosition().z());
                        meshRenderer.renderBlockState(layer, world, blockData.blockPosition().add(offset), blockData.blockState());
                        meshRenderer.popPose();
                    }
                }
            });
        }

        renderer.scale(-Math.min(width / (maxX - minX), height / Math.max(maxY - minY, 8) * 1.1));
        renderer.rotate(Vector3f.XP.rotationDegrees(-30));
        renderer.rotate(Vector3f.YP.rotationDegrees(45));
        renderer.pushPose();
        renderer.translate(-center.x(), -center.y(), -center.z());
        renderer.renderMesh(mesh);
        for (var i = 0; i < blockEntities.size(); i++) {
            var blockPosition = blockEntities.get(i).blockPosition();
            renderer.pushPose();
            renderer.translate(blockPosition.x(), blockPosition.y(), blockPosition.z());
            renderer.renderBlockEntity(layer, world, blockPosition.add(offset), blockEntityInstances.get(i));
            renderer.popPose();
        }
        renderer.popPose();
    }

    private void close() {
        if (mesh != null) {
            mesh.close();
            mesh = null;
        }
    }

    // snapshots are immutable and their equals compares every block, so cache them by identity
    private record Key(Snapshot snapshot) {

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && key.snapshot == snapshot;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(snapshot);
        }
    }

}
