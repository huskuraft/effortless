package dev.huskuraft.effortless.building.structure.builder.standard;

import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.google.common.collect.Sets;

import dev.huskuraft.universal.api.core.Axis;
import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Player;
import dev.huskuraft.universal.api.core.World;
import dev.huskuraft.effortless.building.BuildState;
import dev.huskuraft.effortless.building.Context;
import dev.huskuraft.effortless.building.structure.BuildFeature;
import dev.huskuraft.effortless.building.structure.BuildMode;
import dev.huskuraft.effortless.building.structure.PlaneFilling;
import dev.huskuraft.effortless.building.structure.PlaneLength;
import dev.huskuraft.effortless.building.structure.Surface;
import dev.huskuraft.effortless.building.structure.builder.BlockStructure;
import dev.huskuraft.effortless.building.structure.builder.Structure;

public record Floor(
        PlaneFilling planeFilling,
        PlaneLength planeLength,
        Surface surface
) implements BlockStructure {

    // how far a column looks up or down for the ground
    private static final int SURFACE_DEPTH = 64;

    public Floor() {
        this(PlaneFilling.FILLED, PlaneLength.VARIABLE, Surface.OFF);
    }

    @Override
    public Structure withFeature(BuildFeature feature) {
        return switch (feature.getType()) {
            case PLANE_FILLING -> new Floor((PlaneFilling) feature, planeLength, surface);
            case PLANE_LENGTH -> new Floor(planeFilling, (PlaneLength) feature, surface);
            case SURFACE -> new Floor(planeFilling, planeLength, (Surface) feature);
            default -> this;
        };
    }

    protected static BlockInteraction traceFloor(Player player, Context context, PlaneLength planeLength) {
        return traceFloor(player, context.getInteraction(0), planeLength == PlaneLength.EQUAL);
    }

    protected static BlockInteraction traceFloor(Player player, BlockInteraction start, boolean uniformLength) {
        var center = start.getBlockPosition().getCenter();
        var reach = 1024;
        var skipRaytrace = false;

        var result = Stream.of(
                        new Line.NearestLineCriteria(Axis.Y, player, center, reach, skipRaytrace)
                )
                .filter(AxisCriteria::isInRange)
                .findAny()
                .map(AxisCriteria::tracePlane)
                .orElse(null);

        return BlockStructure.transformUniformLengthInteraction(start, result, uniformLength);
    }

    public static Stream<BlockPosition> collectFloorBlocks(Context context, PlaneFilling planeFilling) {
        Set<BlockPosition> set = Sets.newLinkedHashSet();

        var pos1 = context.getPosition(0);
        var pos2 = context.getPosition(1);

        var x1 = pos1.x();
        var y1 = pos1.y();
        var z1 = pos1.z();
        var x2 = pos2.x();
        var y2 = pos2.y();
        var z2 = pos2.z();

        switch (BlockStructure.getShape(pos1, pos2)) {
            case SINGLE -> Single.addSingleBlock(set, x1, y1, z1);
            case LINE_X, LINE_Y, LINE_Z -> Line.addLineBlocks(set, x1, y1, z1, x2, y2, z2);
            case PLANE_Y -> {
                switch (planeFilling) {
                    case FILLED -> Square.addFullSquareBlocksY(set, x1, x2, y1, z1, z2);
                    case HOLLOW -> Square.addHollowSquareBlocksY(set, x1, x2, y1, z1, z2);
                }
            }
        }

        return set.stream();
    }

    // the open block on top of the ground in this column, or the ground block itself; null without ground in reach
    public static BlockPosition findSurface(BlockPosition position, Predicate<BlockPosition> isOpen, boolean ground) {
        var x = position.x();
        var y = position.y();
        var z = position.z();
        if (isOpen.test(position)) {
            for (var depth = 0; depth < SURFACE_DEPTH && isOpen.test(new BlockPosition(x, y - 1, z)); depth++) {
                y--;
            }
            if (isOpen.test(new BlockPosition(x, y - 1, z))) {
                return null;
            }
        } else {
            for (var height = 0; height < SURFACE_DEPTH && !isOpen.test(new BlockPosition(x, y, z)); height++) {
                y++;
            }
            if (!isOpen.test(new BlockPosition(x, y, z))) {
                return null;
            }
        }
        return new BlockPosition(x, ground ? y - 1 : y, z);
    }

    @Override
    public Stream<BlockPosition> collect(Context context, World world) {
        if (surface != Surface.ON || context.interactionsSize() < 2) {
            return collect(context);
        }
        var breaking = context.buildState() == BuildState.BREAK_BLOCK;
        Predicate<BlockPosition> isOpen = position -> {
            var blockState = world.getBlockState(position);
            return blockState.isAir() || blockState.isReplaceable();
        };
        return collectFloorBlocks(context, planeFilling).map(position -> findSurface(position, isOpen, breaking)).filter(Objects::nonNull).distinct();
    }

    public BlockInteraction trace(Player player, Context context, int index) {
        return switch (index) {
            case 0 -> Single.traceSingle(player, context);
            case 1 -> Floor.traceFloor(player, context, planeLength);
            default -> null;
        };
    }

    public Stream<BlockPosition> collect(Context context, int index) {
        return switch (index) {
            case 1 -> Single.collectSingleBlocks(context);
            case 2 -> Floor.collectFloorBlocks(context, planeFilling);
            default -> Stream.empty();
        };
    }

    @Override
    public int traceSize(Context context) {
        return 2;
    }

    @Override
    public BuildMode getMode() {
        return BuildMode.FLOOR;
    }

}
