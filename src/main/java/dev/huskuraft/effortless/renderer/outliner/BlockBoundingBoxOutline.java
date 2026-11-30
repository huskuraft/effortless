package dev.huskuraft.effortless.renderer.outliner;

import java.awt.*;

import dev.huskuraft.universal.api.core.Axis;
import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.math.BoundingBox3d;
import dev.huskuraft.universal.api.math.MathUtils;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.platform.ClientEntrance;
import dev.huskuraft.universal.api.renderer.LightTexture;
import dev.huskuraft.universal.api.renderer.Renderer;
import dev.huskuraft.universal.api.text.Text;
import dev.huskuraft.universal.api.utils.ColorUtils;

public class BlockBoundingBoxOutline extends Outline {

    private static final float LABEL_SCALE = 0.025f;
    private static final float LABEL_BACKGROUND_OPACITY = 0.8f;
    private static final double FOCUS_EPSILON = 1.0E-7;

    protected BoundingBox3d bb;

    public BlockBoundingBoxOutline(BoundingBox3d bb) {
        this.setBounds(bb);
    }

    @Override
    public void render(Renderer renderer, float deltaTick) {
        renderBB(renderer, getRenderBounds(deltaTick));
    }

    @Override
    public void renderOverlay(Renderer renderer, float deltaTick) {
        var bounds = getRenderBounds(deltaTick);
        renderDimensions(renderer, getBorder(renderer, bounds), bounds);
    }

    protected BoundingBox3d getRenderBounds(float deltaTick) {
        return bb;
    }

    private static boolean isCameraInside(Renderer renderer, BoundingBox3d bb) {
        return bb.contains(renderer.getCamera().position());
    }

    private static BoundingBox3d getBorder(Renderer renderer, BoundingBox3d bb) {
        return bb.inflate(isCameraInside(renderer, bb) ? -1 / 128d : 1 / 128d);
    }

    public void renderBB(Renderer renderer, BoundingBox3d bb) {
        var noCull = isCameraInside(renderer, bb) || params.disableCull;
        bb = getBorder(renderer, bb);

        var xyz = new Vector3d(bb.minX(), bb.minY(), bb.minZ());
        var Xyz = new Vector3d(bb.maxX(), bb.minY(), bb.minZ());
        var xYz = new Vector3d(bb.minX(), bb.maxY(), bb.minZ());
        var XYz = new Vector3d(bb.maxX(), bb.maxY(), bb.minZ());
        var xyZ = new Vector3d(bb.minX(), bb.minY(), bb.maxZ());
        var XyZ = new Vector3d(bb.maxX(), bb.minY(), bb.maxZ());
        var xYZ = new Vector3d(bb.minX(), bb.maxY(), bb.maxZ());
        var XYZ = new Vector3d(bb.maxX(), bb.maxY(), bb.maxZ());

        var start = xyz;
        renderAACuboidLine(renderer, start, Xyz);
        renderAACuboidLine(renderer, start, xYz);
        renderAACuboidLine(renderer, start, xyZ);

        start = XyZ;
        renderAACuboidLine(renderer, start, xyZ);
        renderAACuboidLine(renderer, start, XYZ);
        renderAACuboidLine(renderer, start, Xyz);

        start = XYz;
        renderAACuboidLine(renderer, start, xYz);
        renderAACuboidLine(renderer, start, Xyz);
        renderAACuboidLine(renderer, start, XYZ);

        start = xYZ;
        renderAACuboidLine(renderer, start, XYZ);
        renderAACuboidLine(renderer, start, xyZ);
        renderAACuboidLine(renderer, start, xYz);

        renderFace(renderer, Direction.NORTH, xYz, XYz, Xyz, xyz, noCull);
        renderFace(renderer, Direction.SOUTH, XYZ, xYZ, xyZ, XyZ, noCull);
        renderFace(renderer, Direction.EAST, XYz, XYZ, XyZ, Xyz, noCull);
        renderFace(renderer, Direction.WEST, xYZ, xYz, xyz, xyZ, noCull);
        renderFace(renderer, Direction.UP, xYZ, XYZ, XYz, xYz, noCull);
        renderFace(renderer, Direction.DOWN, xyz, Xyz, XyZ, xyZ, noCull);
    }

    private void renderDimensions(Renderer renderer, BoundingBox3d border, BoundingBox3d dimensions) {
        var focus = getViewFocus(dimensions);
        var edgeX = getClosestEdge(focus.x(), border.minX(), border.maxX());
        var edgeY = getClosestEdge(focus.y(), border.minY(), border.maxY());
        var edgeZ = getClosestEdge(focus.z(), border.minZ(), border.maxZ());
        var x = getEndBlockCenter(edgeX, border.minX(), dimensions.minX(), dimensions.maxX());
        var y = getEndBlockCenter(edgeY, border.minY(), dimensions.minY(), dimensions.maxY());
        var z = getEndBlockCenter(edgeZ, border.minZ(), dimensions.minZ(), dimensions.maxZ());
        var xSize = MathUtils.round(dimensions.getXSize());
        var ySize = MathUtils.round(dimensions.getYSize());
        var zSize = MathUtils.round(dimensions.getZSize());

        if (xSize > 1) {
            renderDimension(renderer, new Vector3d(x, edgeY, edgeZ), xSize);
        }
        if (ySize > 1) {
            renderDimension(renderer, new Vector3d(edgeX, y, edgeZ), ySize);
        }
        if (zSize > 1) {
            renderDimension(renderer, new Vector3d(edgeX, edgeY, z), zSize);
        }
    }

    private static double getClosestEdge(double value, double min, double max) {
        return MathUtils.abs(value - min) <= MathUtils.abs(value - max) ? min : max;
    }

    private static double getEndBlockCenter(double edge, double borderMin, double min, double max) {
        return edge == borderMin ? min + 0.5 : max - 0.5;
    }

    private static Vector3d getViewFocus(BoundingBox3d bb) {
        var player = ClientEntrance.getInstance().getClient().getPlayer();
        if (player == null) {
            return bb.getCenter();
        }
        var eye = player.getEyePosition();
        var direction = player.getEyeDirection();
        return eye.add(direction.mul(getViewDistance(bb, eye, direction)));
    }

    private static double getViewDistance(BoundingBox3d bb, Vector3d eye, Vector3d direction) {
        var origin = new double[]{eye.x(), eye.y(), eye.z()};
        var delta = new double[]{direction.x(), direction.y(), direction.z()};
        var min = new double[]{bb.minX(), bb.minY(), bb.minZ()};
        var max = new double[]{bb.maxX(), bb.maxY(), bb.maxZ()};
        var near = 0d;
        var far = Double.POSITIVE_INFINITY;

        for (var axis = 0; axis < 3; axis++) {
            if (MathUtils.abs(delta[axis]) < FOCUS_EPSILON) {
                if (origin[axis] < min[axis] || origin[axis] > max[axis]) {
                    far = Double.NEGATIVE_INFINITY;
                }
                continue;
            }
            var entry = (min[axis] - origin[axis]) / delta[axis];
            var exit = (max[axis] - origin[axis]) / delta[axis];
            near = MathUtils.max(near, MathUtils.min(entry, exit));
            far = MathUtils.min(far, MathUtils.max(entry, exit));
        }

        if (near > far) {
            return MathUtils.max(0, bb.getCenter().sub(eye).dot(direction));
        }
        return near;
    }

    private void renderDimension(Renderer renderer, Vector3d position, long length) {
        var typeface = ClientEntrance.getInstance().getClient().getTypeface();
        var text = Text.text(String.valueOf(length));
        var x = -typeface.measureWidth(text) / 2;
        var y = -typeface.getLineHeight() / 2;
        var color = getParams().getTextColor().getRGB();
        var background = ColorUtils.setAlpha(0x000000, LABEL_BACKGROUND_OPACITY * getParams().alpha);

        renderer.pushPose();
        renderer.translate(position.sub(renderer.getCamera().position()));
        renderer.rotate(renderer.getCamera().rotation());
        renderer.scale(-LABEL_SCALE, -LABEL_SCALE, LABEL_SCALE);
        renderer.renderText(typeface, text, x, y, color, background, false, true, LightTexture.FULL_BRIGHT);
        renderer.renderText(typeface, text, x, y, color, 0, false, true, LightTexture.FULL_BRIGHT);
        renderer.popPose();
    }

    protected void renderFace(Renderer renderer, Direction direction, Vector3d p1, Vector3d p2,
                              Vector3d p3, Vector3d p4, boolean noCull) {
        if (!params.faceTexture.isPresent())
            return;

        var faceTexture = params.faceTexture.get();
        var alphaBefore = params.alpha;
        params.alpha =
                direction == params.getHighlightedFace() && params.highlightedFaceTexture.isPresent() ? 1 : 0.5f;

        var renderLayer = OutlineRenderLayers.outlineTranslucent(faceTexture, !noCull);

        var axis = direction.getAxis();
        var uDiff = p2.sub(p1);
        var vDiff = p4.sub(p1);
        var maxU = (float) MathUtils.abs(axis == Axis.X ? uDiff.z() : uDiff.x());
        var maxV = (float) MathUtils.abs(axis == Axis.Y ? vDiff.z() : vDiff.y());
        renderer.renderQuadUV(renderLayer, p1, p2, p3, p4, 0, 0, maxU, maxV, getParams().getLightMap(), new Color(0, 0, 0, 200).getRGB(), Direction.UP);

        params.alpha = alphaBefore;

    }

    public void setBounds(BoundingBox3d bb) {
        this.bb = bb;
    }

}
