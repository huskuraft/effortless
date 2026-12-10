package dev.huskuraft.effortless.building.structure.builder.standard;

import static dev.huskuraft.effortless.building.structure.builder.StructureTestSupport.box;
import static dev.huskuraft.effortless.building.structure.builder.StructureTestSupport.context;
import static dev.huskuraft.effortless.building.structure.builder.StructureTestSupport.faceConnected;
import static dev.huskuraft.effortless.building.structure.builder.StructureTestSupport.set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.building.structure.CircleStart;
import dev.huskuraft.effortless.building.structure.CubeFilling;
import dev.huskuraft.effortless.building.structure.Dome;
import dev.huskuraft.effortless.building.structure.PlaneFilling;
import dev.huskuraft.universal.api.core.BlockPosition;

class ShapeTest {

    private static BlockPosition at(int x, int y, int z) {
        return new BlockPosition(x, y, z);
    }

    @Test
    void lineGoesBothWays() {
        var forwards = new HashSet<BlockPosition>();
        Line.addXLineBlocks(forwards, -2, 3, 5, 7);
        var backwards = new HashSet<BlockPosition>();
        Line.addXLineBlocks(backwards, 3, -2, 5, 7);
        assertEquals(6, forwards.size());
        assertEquals(forwards, backwards);
        assertTrue(forwards.contains(at(-2, 5, 7)) && forwards.contains(at(3, 5, 7)));
    }

    @Test
    void lineFromAContext() {
        assertEquals(box(0, 64, 0, 0, 70, 0), set(Line.collectLineBlocks(context(at(0, 64, 0), at(0, 70, 0)))));
        assertEquals(Set.of(at(1, 2, 3)), set(Line.collectLineBlocks(context(at(1, 2, 3), at(1, 2, 3)))));
    }

    @Test
    void filledSquareInEveryOrientation() {
        assertEquals(box(0, 0, 0, 0, 3, 4), set(Square.collectSquareBlocks(context(at(0, 0, 0), at(0, 3, 4)), PlaneFilling.FILLED)));
        assertEquals(box(0, 0, 0, 3, 0, 4), set(Square.collectSquareBlocks(context(at(3, 0, 4), at(0, 0, 0)), PlaneFilling.FILLED)));
        assertEquals(box(0, 0, 0, 3, 4, 0), set(Square.collectSquareBlocks(context(at(0, 0, 0), at(3, 4, 0)), PlaneFilling.FILLED)));
    }

    @Test
    void hollowSquareIsItsBorder() {
        var hollow = set(Square.collectSquareBlocks(context(at(0, 0, 0), at(4, 0, 6)), PlaneFilling.HOLLOW));
        assertEquals(2 * (5 + 7) - 4, hollow.size());
        assertFalse(hollow.contains(at(2, 0, 3)));
        assertTrue(hollow.contains(at(0, 0, 3)) && hollow.contains(at(4, 0, 6)));
        assertTrue(faceConnected(hollow));
    }

    @Test
    void squareDegeneratesToALineOrABlock() {
        assertEquals(box(0, 0, 0, 5, 0, 0), set(Square.collectSquareBlocks(context(at(0, 0, 0), at(5, 0, 0)), PlaneFilling.HOLLOW)));
        assertEquals(Set.of(at(2, 2, 2)), set(Square.collectSquareBlocks(context(at(2, 2, 2), at(2, 2, 2)), PlaneFilling.FILLED)));
    }

    @Test
    void wallsAreVerticalAndFloorsHorizontal() {
        assertEquals(box(0, 0, 0, 3, 2, 0), set(Wall.collectWallBlocks(context(at(0, 0, 0), at(3, 2, 0)), PlaneFilling.FILLED)));
        assertEquals(box(0, 0, 0, 0, 2, 3), set(Wall.collectWallBlocks(context(at(0, 0, 0), at(0, 2, 3)), PlaneFilling.FILLED)));
        assertEquals(box(0, 5, 0, 3, 5, 2), set(Floor.collectFloorBlocks(context(at(0, 5, 0), at(3, 5, 2)), PlaneFilling.FILLED)));
        // A horizontal pair is not a wall, a vertical pair not a floor.
        assertTrue(set(Wall.collectWallBlocks(context(at(0, 0, 0), at(3, 0, 3)), PlaneFilling.FILLED)).isEmpty());
        assertTrue(set(Floor.collectFloorBlocks(context(at(0, 0, 0), at(3, 3, 0)), PlaneFilling.FILLED)).isEmpty());
    }

    @Test
    void cubeFillings() {
        int a = 4, b = 5, c = 6;
        var full = new HashSet<BlockPosition>();
        Cuboid.addFullCubeBlocks(full, 0, a - 1, 0, b - 1, 0, c - 1);
        assertEquals(a * b * c, full.size());
        var hollow = new HashSet<BlockPosition>();
        Cuboid.addHollowCubeBlocks(hollow, 0, a - 1, 0, b - 1, 0, c - 1);
        assertEquals(a * b * c - (a - 2) * (b - 2) * (c - 2), hollow.size());
        var skeleton = new HashSet<BlockPosition>();
        Cuboid.addSkeletonCubeBlocks(skeleton, 0, a - 1, 0, b - 1, 0, c - 1);
        assertEquals(4 * (a + b + c) - 16, skeleton.size());
        assertTrue(full.containsAll(hollow) && hollow.containsAll(skeleton));
        assertTrue(faceConnected(skeleton));
    }

    @Test
    void cubeFromThreeClicks() {
        var context = context(at(0, 0, 0), at(3, 0, 3), at(3, 3, 3));
        assertEquals(box(0, 0, 0, 3, 3, 3), set(Cuboid.collectCubeBlocks(context, CubeFilling.FILLED)));
        var hollow = set(Cuboid.collectCubeBlocks(context, CubeFilling.HOLLOW));
        assertEquals(4 * 4 * 4 - 2 * 2 * 2, hollow.size());
        assertEquals(4 * 12 - 16, set(Cuboid.collectCubeBlocks(context, CubeFilling.SKELETON)).size());
    }

    @Test
    void circleMembership() {
        // Radius 2 around the origin: the centre and the axis tips are in, the diagonal corner is out.
        assertTrue(Circle.isPosInCircle(0, 0, 2, 2, 0, 0, true));
        assertTrue(Circle.isPosInCircle(0, 0, 2, 2, 2, 0, true));
        assertFalse(Circle.isPosInCircle(0, 0, 2, 2, 2, 2, true));
        assertFalse(Circle.isPosInCircle(0, 0, 2, 2, 0, 0, false), "a hollow circle has no centre");
        assertTrue(Circle.isPosInCircle(0, 0, 2, 2, 2, 0, false));
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                assertEquals(Circle.isPosInCircle(0, 0, 2, 3, x, y, true), Circle.isPosInCircle(0, 0, 2, 3, -x, -y, true), "symmetric at " + x + "," + y);
            }
        }
    }

    @Test
    void sphereMembershipIsSymmetric() {
        var filled = new HashSet<BlockPosition>();
        Sphere.addSphereBlocks(filled, -3, -3, -3, 3, 3, 3, 0, 0, 0, 3, 3, 3, true);
        var hollow = new HashSet<BlockPosition>();
        Sphere.addSphereBlocks(hollow, -3, -3, -3, 3, 3, 3, 0, 0, 0, 3, 3, 3, false);
        assertTrue(filled.contains(BlockPosition.ZERO));
        assertFalse(hollow.contains(BlockPosition.ZERO));
        assertTrue(filled.containsAll(hollow));
        for (var position : filled) {
            assertTrue(filled.contains(at(-position.x(), position.y(), position.z())));
            assertTrue(filled.contains(at(position.z(), position.x(), position.y())), "the same in every axis order");
        }
    }

    @Test
    void diagonalLineJoinsItsEnds() {
        var line = set(DiagonalLine.collectDiagonalLine(at(0, 0, 0), at(5, 3, 2), 0, false));
        assertTrue(line.contains(at(0, 0, 0)) && line.contains(at(5, 3, 2)));
        assertEquals(line, set(DiagonalLine.collectDiagonalLine(at(5, 3, 2), at(0, 0, 0), 0, false)), "the same line both ways");
        for (var position : line) {
            assertTrue(position.x() >= 0 && position.x() <= 5 && position.y() >= 0 && position.y() <= 3 && position.z() >= 0 && position.z() <= 2);
        }
    }

    // radius and hollow used to be ignored
    @Test
    void diagonalLineHonoursRadiusAndHollow() {
        var line = set(DiagonalLine.collectDiagonalLine(at(0, 0, 0), at(8, 0, 0), 0, false));
        var tube = set(DiagonalLine.collectDiagonalLine(at(0, 0, 0), at(8, 0, 0), 2, false));
        var hollowTube = set(DiagonalLine.collectDiagonalLine(at(0, 0, 0), at(8, 0, 0), 2, true));
        assertEquals(9, line.size());
        assertTrue(tube.containsAll(line) && tube.contains(at(4, 2, 0)) && tube.contains(at(4, 0, -2)), "radius 2 reaches two blocks out");
        assertFalse(tube.contains(at(4, 2, 2)), "a round tube, not a square one");
        assertFalse(hollowTube.contains(at(4, 0, 0)), "the core is gone");
        assertTrue(hollowTube.contains(at(4, 2, 0)), "the shell stays");
        assertTrue(tube.containsAll(hollowTube));
    }

    @Test
    void diagonalLineListOverloadHonoursRadius() {
        var tube = set(DiagonalLine.collectDiagonalLine(java.util.List.of(at(0, 0, 0), at(8, 0, 0)), 2, false));
        assertTrue(tube.contains(at(4, 2, 0)));
        assertEquals(set(DiagonalLine.collectDiagonalLine(at(0, 0, 0), at(8, 0, 0), 2, false)), tube, "both overloads agree");
    }

    @Test
    void domeKeepsTheHalfAboveItsBase() {
        var base = context(at(-4, 64, -4), at(4, 64, 4), at(4, 68, 4));
        var sphere = set(Sphere.collectSphereBlocks(base, CircleStart.CORNER, PlaneFilling.FILLED, Dome.OFF));
        var dome = set(Sphere.collectSphereBlocks(base, CircleStart.CORNER, PlaneFilling.FILLED, Dome.ON));
        assertFalse(dome.isEmpty());
        assertTrue(dome.stream().allMatch(position -> position.y() >= 64 && position.y() <= 68));
        assertTrue(dome.contains(at(0, 64, 0)) && dome.contains(at(0, 68, 0)), "from the base up to the third point");
        assertTrue(dome.contains(at(4, 64, 0)), "the base is the widest layer");
        assertFalse(dome.equals(sphere));
    }

    @Test
    void connectedFloodsAnEnclosedLayer() {
        var walls = new HashSet<BlockPosition>();
        for (var i = -3; i <= 3; i++) {
            walls.add(at(i, 0, -3));
            walls.add(at(i, 0, 3));
            walls.add(at(-3, 0, i));
            walls.add(at(3, 0, i));
        }
        assertEquals(box(-2, 0, -2, 2, 0, 2), Single.collectConnectedBlocks(at(0, 0, 0), position -> position.y() == 0 && !walls.contains(position), 1000));
        walls.remove(at(3, 0, 0));
        assertTrue(Single.collectConnectedBlocks(at(0, 0, 0), position -> position.y() == 0 && !walls.contains(position), 1000).isEmpty(), "a gap lets it out, so it fills nothing");
    }

    @Test
    void surfaceFollowsTheGround() {
        // ground up to y 60 for x < 0, up to y 63 from x 0
        Predicate<BlockPosition> isOpen = position -> position.y() > (position.x() < 0 ? 60 : 63);
        assertEquals(at(-1, 61, 0), Floor.findSurface(at(-1, 70, 0), isOpen, false), "drops onto lower ground");
        assertEquals(at(2, 64, 0), Floor.findSurface(at(2, 62, 0), isOpen, false), "rises out of higher ground");
        assertEquals(at(2, 63, 0), Floor.findSurface(at(2, 62, 0), isOpen, true), "or takes the ground block itself");
        assertEquals(null, Floor.findSurface(at(0, 300, 0), isOpen, false), "no ground in reach");
    }

    @Test
    void arcPassesThroughItsBend() {
        var arc = set(DiagonalLine.collectArcBlocks(at(0, 64, 0), at(10, 64, 0), at(5, 64, 4)));
        assertTrue(arc.contains(at(0, 64, 0)) && arc.contains(at(10, 64, 0)) && arc.contains(at(5, 64, 4)));
        assertTrue(arc.stream().allMatch(position -> position.y() == 64 && position.z() >= 0 && position.z() <= 4));
        assertFalse(arc.contains(at(5, 64, 0)), "curved, not straight");
    }

    @Test
    void arcWallRaisesTheCurve() {
        var wall = set(DiagonalWall.collectArcWallBlocks(context(at(0, 64, 0), at(10, 64, 0), at(5, 64, 4), at(10, 67, 0))));
        var base = set(DiagonalLine.collectArcBlocks(at(0, 64, 0), at(10, 64, 0), at(5, 64, 4)));
        assertEquals(base.size() * 4, wall.size(), "the curve on every layer from 64 to 67");
        assertTrue(wall.contains(at(5, 67, 4)));
    }

}
