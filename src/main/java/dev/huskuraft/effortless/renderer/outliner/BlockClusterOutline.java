package dev.huskuraft.effortless.renderer.outliner;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.huskuraft.universal.api.core.Axis;
import dev.huskuraft.universal.api.core.AxisDirection;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.renderer.Mesh;
import dev.huskuraft.universal.api.renderer.RenderLayer;
import dev.huskuraft.universal.api.renderer.Renderer;

public class BlockClusterOutline extends Outline {

    private static Vector3d xyz = new Vector3d(-.5, -.5, -.5);
    private static Vector3d Xyz = new Vector3d(.5, -.5, -.5);
    private static Vector3d xYz = new Vector3d(-.5, .5, -.5);
    private static Vector3d XYz = new Vector3d(.5, .5, -.5);
    private static Vector3d xyZ = new Vector3d(-.5, -.5, .5);
    private static Vector3d XyZ = new Vector3d(.5, -.5, .5);
    private static Vector3d xYZ = new Vector3d(-.5, .5, .5);
    private static Vector3d XYZ = new Vector3d(.5, .5, .5);

    private final List<BlockPosition> selection;
    private final Cluster cluster;
    private Mesh edgeMesh;
    private Mesh overlapEdgeMesh;
    private Mesh faceMesh;

    public BlockClusterOutline(List<BlockPosition> selection) {
        this.selection = selection;
        this.cluster = new Cluster();
        selection.forEach(cluster::include);
    }

    public boolean hasSelection(List<BlockPosition> selection) {
        return this.selection.equals(selection);
    }

    @Override
    public void render(Renderer renderer, float deltaTick) {
        var camera = renderer.getCamera().position();
        // fading changes the width and alpha on every frame
        if (params.alpha < 1) {
            renderEdges(renderer, camera);
            renderFaces(renderer, camera);
            return;
        }
        if (edgeMesh == null && faceMesh == null) {
            bake(renderer);
        }
        renderer.pushPose();
        renderer.translate(getOrigin().toVector3d().sub(camera));
        if (edgeMesh != null) {
            renderer.renderMesh(edgeMesh);
            renderer.renderMesh(overlapEdgeMesh);
        }
        if (faceMesh != null) {
            renderer.renderMesh(faceMesh);
        }
        renderer.popPose();
    }

    private void bake(Renderer renderer) {
        var origin = getOrigin().toVector3d();
        if (!cluster.visibleEdges.isEmpty() && params.getLineWidth() > 0) {
            edgeMesh = renderer.bakeMesh(OutlineRenderLayers.outlineSolid(), meshRenderer -> renderEdges(meshRenderer, OutlineRenderLayers.outlineSolid(), origin));
            overlapEdgeMesh = renderer.bakeMesh(OutlineRenderLayers.outlineSolid(true), meshRenderer -> renderEdges(meshRenderer, OutlineRenderLayers.outlineSolid(true), origin));
        }
        if (!cluster.visibleFaces.isEmpty() && params.faceTexture.isPresent()) {
            faceMesh = renderer.bakeMesh(OutlineRenderLayers.outlineTranslucent(params.faceTexture.get(), true), meshRenderer -> renderFaces(meshRenderer, origin));
        }
    }

    private BlockPosition getOrigin() {
        return selection.isEmpty() ? BlockPosition.ZERO : selection.get(0);
    }

    @Override
    public void close() {
        if (edgeMesh != null) {
            edgeMesh.close();
            edgeMesh = null;
            overlapEdgeMesh.close();
            overlapEdgeMesh = null;
        }
        if (faceMesh != null) {
            faceMesh.close();
            faceMesh = null;
        }
    }

    private void renderEdges(Renderer renderer, Vector3d origin) {
        renderEdges(renderer, OutlineRenderLayers.outlineSolid(), origin);
        renderEdges(renderer, OutlineRenderLayers.outlineSolid(true), origin);
    }

    private void renderEdges(Renderer renderer, RenderLayer renderLayer, Vector3d origin) {
        cluster.visibleEdges.forEach(edge -> {
            var start = edge.blockPosition.toVector3d();
            var direction = Direction.get(AxisDirection.POSITIVE, edge.axis);
            renderAACuboidLineAt(renderer, renderLayer, start.sub(origin), edge.blockPosition.relative(direction).toVector3d().sub(origin));
        });
    }

    private void renderFaces(Renderer renderer, Vector3d origin) {
        var faceTexture = params.faceTexture;
        if (!faceTexture.isPresent())
            return;

        var renderLayer = OutlineRenderLayers.outlineTranslucent(faceTexture.get(), true);
        cluster.visibleFaces.forEach((face, axisDirection) -> {
            var direction = Direction.get(axisDirection, face.axis);
            var pos = face.blockPosition;
            if (axisDirection == AxisDirection.POSITIVE)
                pos = pos.relative(direction.getOpposite());
//            var buffer = renderer.buffer().getBuffer(renderLayer);
            renderBlockFace(renderer, renderLayer, pos, direction, origin);
        });
    }

    protected void renderBlockFace(Renderer renderer, RenderLayer renderLayer, BlockPosition blockPosition, Direction face, Vector3d origin) {
        var center = blockPosition.getCenter();
        var offset = face.getNormal().toVector3d();
        offset = offset.mul(1 / 128d);
        center = center.sub(origin).add(offset);

        renderer.pushPose();
        renderer.translate(center);

        switch (face) {
            case DOWN ->
                    renderer.renderQuad(renderLayer, xyz, Xyz, XyZ, xyZ, params.getLightMap(), params.getColor().getRGB(), face);
            case EAST ->
                    renderer.renderQuad(renderLayer, XYz, XYZ, XyZ, Xyz, params.getLightMap(), params.getColor().getRGB(), face);
            case NORTH ->
                    renderer.renderQuad(renderLayer, xYz, XYz, Xyz, xyz, params.getLightMap(), params.getColor().getRGB(), face);
            case SOUTH ->
                    renderer.renderQuad(renderLayer, XYZ, xYZ, xyZ, XyZ, params.getLightMap(), params.getColor().getRGB(), face);
            case UP ->
                    renderer.renderQuad(renderLayer, xYZ, XYZ, XYz, xYz, params.getLightMap(), params.getColor().getRGB(), face);
            case WEST ->
                    renderer.renderQuad(renderLayer, xYZ, xYz, xyz, xyZ, params.getLightMap(), params.getColor().getRGB(), face);
        }

        renderer.popPose();
    }

    private static class Cluster {

        private final Map<MergeEntry, AxisDirection> visibleFaces;
        private final Set<MergeEntry> visibleEdges;

        public Cluster() {
            visibleEdges = new HashSet<>();
            visibleFaces = new HashMap<>();
        }

        public void include(BlockPosition blockPosition) {

            // 6 FACES
            for (var axis : Iterate.axes) {
                var direction = Direction.get(AxisDirection.POSITIVE, axis);
                for (var offset : Iterate.zeroAndOne) {
                    var entry = new MergeEntry(axis, blockPosition.relative(direction, offset));
                    if (visibleFaces.remove(entry) == null)
                        visibleFaces.put(entry, offset == 0 ? AxisDirection.NEGATIVE : AxisDirection.POSITIVE);
                }
            }

            // 12 EDGES
            for (var axis : Iterate.axes) {
                for (var axis2 : Iterate.axes) {
                    if (axis == axis2)
                        continue;
                    for (var axis3 : Iterate.axes) {
                        if (axis == axis3)
                            continue;
                        if (axis2 == axis3)
                            continue;

                        var direction = Direction.get(AxisDirection.POSITIVE, axis2);
                        var direction2 = Direction.get(AxisDirection.POSITIVE, axis3);

                        for (var offset : Iterate.zeroAndOne) {
                            var entryPos = blockPosition.relative(direction, offset);
                            for (var offset2 : Iterate.zeroAndOne) {
                                entryPos = entryPos.relative(direction2, offset2);
                                var entry = new MergeEntry(axis, entryPos);
                                if (!visibleEdges.remove(entry))
                                    visibleEdges.add(entry);
                            }
                        }
                    }

                    break;
                }
            }

        }

    }

    private static class MergeEntry {

        private final Axis axis;
        private final BlockPosition blockPosition;

        public MergeEntry(Axis axis, BlockPosition blockPosition) {
            this.axis = axis;
            this.blockPosition = blockPosition;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o)
                return true;
            if (!(o instanceof MergeEntry other))
                return false;

            return this.axis == other.axis && this.blockPosition.equals(other.blockPosition);
        }

        @Override
        public int hashCode() {
            // blockPosition.hashCode() put neighbouring blocks in the same buckets
            return (blockPosition.x() * 73856093 ^ blockPosition.y() * 19349663 ^ blockPosition.z() * 83492791) * 3 + axis.ordinal();
        }
    }

    private static class Iterate {

        public static final boolean[] trueAndFalse = {true, false};
        public static final boolean[] falseAndTrue = {false, true};
        public static final int[] zeroAndOne = {0, 1};
        public static final int[] positiveAndNegative = {1, -1};
        public static final Direction[] DIRECTIONS = Direction.values();
        public static final Direction[] HORIZONTAL_DIRECTION = getHorizontals();
        public static final Axis[] axes = Axis.values();
        public static final EnumSet<Axis> axisSet = EnumSet.allOf(Axis.class);

        private static Direction[] getHorizontals() {
            Direction[] directions = new Direction[4];
            for (int i = 0; i < 4; i++)
                directions[i] = Direction.from2DDataValue(i);
            return directions;
        }

        public static Direction[] directionsInAxis(Axis axis) {
            return switch (axis) {
                case X -> new Direction[]{Direction.EAST, Direction.WEST};
                case Y -> new Direction[]{Direction.UP, Direction.DOWN};
                default -> new Direction[]{Direction.SOUTH, Direction.NORTH};
            };
        }

        public static List<BlockPosition> hereAndBelow(BlockPosition blockPosition) {
            return Arrays.asList(blockPosition, blockPosition.below());
        }

        public static List<BlockPosition> hereBelowAndAbove(BlockPosition blockPosition) {
            return Arrays.asList(blockPosition, blockPosition.below(), blockPosition.above());
        }
    }


}
