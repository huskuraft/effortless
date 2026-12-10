package dev.huskuraft.effortless.building.structure.builder.standard;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import com.google.common.collect.Sets;

import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.math.MathUtils;
import dev.huskuraft.effortless.building.Context;
import dev.huskuraft.effortless.building.structure.Arc;
import dev.huskuraft.effortless.building.structure.BuildFeature;
import dev.huskuraft.effortless.building.structure.BuildMode;
import dev.huskuraft.effortless.building.structure.builder.BlockStructure;
import dev.huskuraft.effortless.building.structure.builder.Structure;

public record DiagonalLine(
        Arc arc
) implements BlockStructure {

    public DiagonalLine() {
        this(Arc.OFF);
    }

    @Override
    public Structure withFeature(BuildFeature feature) {
        return switch (feature.getType()) {
            case ARC -> new DiagonalLine((Arc) feature);
            default -> this;
        };
    }

    private static Set<BlockPosition> getDiagonalLine(List<BlockPosition> positions, int radius, boolean hollow) {
        Set<BlockPosition> result = Sets.newLinkedHashSet();

        for (int i = 0; !positions.isEmpty() && i < positions.size() - 1; i++) {
            var pos1 = positions.get(i);
            var pos2 = positions.get(i + 1);

            var x1 = pos1.x();
            var y1 = pos1.y();
            var z1 = pos1.z();
            var x2 = pos2.x();
            var y2 = pos2.y();
            var z2 = pos2.z();
            var tipx = x1;
            var tipy = y1;
            var tipz = z1;
            var dx = MathUtils.abs(x2 - x1);
            var dy = MathUtils.abs(y2 - y1);
            var dz = MathUtils.abs(z2 - z1);

            if (dx + dy + dz == 0) {
                result.add(BlockPosition.at(tipx, tipy, tipz));
                continue;
            }

            int dm = MathUtils.max(MathUtils.max(dx, dy), dz);
            if (dm == dx) {
                for (var domstep = 0; domstep <= dx; domstep++) {
                    tipx = x1 + domstep * (x2 - x1 > 0 ? 1 : -1);
                    tipy = (int) MathUtils.round(y1 + domstep * ((double) dy) / ((double) dx) * (y2 - y1 > 0 ? 1 : -1));
                    tipz = (int) MathUtils.round(z1 + domstep * ((double) dz) / ((double) dx) * (z2 - z1 > 0 ? 1 : -1));

                    result.add(BlockPosition.at(tipx, tipy, tipz));
                }
            } else if (dm == dy) {
                for (var domstep = 0; domstep <= dy; domstep++) {
                    tipy = y1 + domstep * (y2 - y1 > 0 ? 1 : -1);
                    tipx = (int) MathUtils.round(x1 + domstep * ((double) dx) / ((double) dy) * (x2 - x1 > 0 ? 1 : -1));
                    tipz = (int) MathUtils.round(z1 + domstep * ((double) dz) / ((double) dy) * (z2 - z1 > 0 ? 1 : -1));

                    result.add(BlockPosition.at(tipx, tipy, tipz));
                }
            } else /* if (dm == dz) */ {
                for (var domstep = 0; domstep <= dz; domstep++) {
                    tipz = z1 + domstep * (z2 - z1 > 0 ? 1 : -1);
                    tipy = (int) MathUtils.round(y1 + domstep * ((double) dy) / ((double) dz) * (y2 - y1 > 0 ? 1 : -1));
                    tipx = (int) MathUtils.round(x1 + domstep * ((double) dx) / ((double) dz) * (x2 - x1 > 0 ? 1 : -1));

                    result.add(BlockPosition.at(tipx, tipy, tipz));
                }
            }
        }

        result = BlockStructure.getBallooned(result, radius);
        if (hollow) result = BlockStructure.getHollowed(result);
        return result;
    }

    protected static Stream<BlockPosition> collectDiagonalLine(Context context) {
        return getDiagonalLine(context.getPositions(), 0, false).stream();
    }

    public static Stream<BlockPosition> collectDiagonalLine(List<BlockPosition> positions, int radius, boolean hollow) {
        return getDiagonalLine(positions, radius, hollow).stream();
    }

    public static Stream<BlockPosition> collectDiagonalLine(BlockPosition pos1, BlockPosition pos2, int radius, boolean hollow) {
        return getDiagonalLine(List.of(pos1, pos2), radius, hollow).stream();
    }

    // a curve from start to end that passes through the bend halfway
    public static Stream<BlockPosition> collectArcBlocks(BlockPosition start, BlockPosition end, BlockPosition bend) {
        var controlX = 2 * bend.x() - (start.x() + end.x()) / 2.0;
        var controlY = 2 * bend.y() - (start.y() + end.y()) / 2.0;
        var controlZ = 2 * bend.z() - (start.z() + end.z()) / 2.0;
        var steps = 8 + 2 * (MathUtils.abs(end.x() - start.x()) + MathUtils.abs(end.y() - start.y()) + MathUtils.abs(end.z() - start.z()))
                + 4 * (MathUtils.abs(bend.x() - start.x()) + MathUtils.abs(bend.y() - start.y()) + MathUtils.abs(bend.z() - start.z()));
        var points = new ArrayList<BlockPosition>();
        for (var i = 0; i <= steps; i++) {
            var t = (double) i / steps;
            var a = (1 - t) * (1 - t);
            var b = 2 * (1 - t) * t;
            var c = t * t;
            var point = new BlockPosition(
                    (int) Math.round(a * start.x() + b * controlX + c * end.x()),
                    (int) Math.round(a * start.y() + b * controlY + c * end.y()),
                    (int) Math.round(a * start.z() + b * controlZ + c * end.z()));
            if (points.isEmpty() || !points.get(points.size() - 1).equals(point)) {
                points.add(point);
            }
        }
        if (points.size() == 1) {
            return points.stream();
        }
        return collectDiagonalLine(points, 0, false);
    }

    public BlockInteraction trace(Player player, Context context, int index) {
        return switch (index) {
            case 0 -> Single.traceSingle(player, context);
            case 1 -> Single.traceSingle(player, context);
            case 2 -> Single.traceSingle(player, context);
            default -> null;
        };
    }

    public Stream<BlockPosition> collect(Context context, int index) {
        return switch (index) {
            case 1 -> Single.collectSingleBlocks(context);
            case 2 -> DiagonalLine.collectDiagonalLine(context);
            case 3 -> DiagonalLine.collectArcBlocks(context.getPosition(0), context.getPosition(1), context.getPosition(2));
            default -> Stream.empty();
        };
    }

    @Override
    public int traceSize(Context context) {
        return arc == Arc.ON ? 3 : 2;
    }

    @Override
    public BuildMode getMode() {
        return BuildMode.DIAGONAL_LINE;
    }
}
