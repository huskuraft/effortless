package dev.huskuraft.effortless.building.structure.builder;

import static dev.huskuraft.effortless.building.structure.builder.StructureTestSupport.box;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.core.BlockPosition;

class BlockStructureTest {

    @Test
    void shapeOfTwoCorners() {
        assertSame(TraceShape.SINGLE, TraceShape.fromPosition(1, 2, 3, 1, 2, 3));
        assertSame(TraceShape.LINE_X, TraceShape.fromPosition(0, 0, 0, 5, 0, 0));
        assertSame(TraceShape.LINE_Y, TraceShape.fromPosition(0, 0, 0, 0, -5, 0));
        assertSame(TraceShape.LINE_Z, TraceShape.fromPosition(0, 0, 0, 0, 0, 5));
        assertSame(TraceShape.PLANE_X, TraceShape.fromPosition(0, 0, 0, 0, 3, 3));
        assertSame(TraceShape.PLANE_Y, TraceShape.fromPosition(0, 0, 0, 3, 0, 3));
        assertSame(TraceShape.PLANE_Z, TraceShape.fromPosition(0, 0, 0, 3, 3, 0));
        assertSame(TraceShape.CUBE, TraceShape.fromPosition(0, 0, 0, 1, 1, 1));
        assertSame(TraceShape.PLANE_Y, BlockStructure.getShape(new BlockPosition(0, 4, 0), new BlockPosition(2, 4, -2)));
    }

    @Test
    void hollowedKeepsOnlyTheSurface() {
        var cube = box(0, 0, 0, 4, 4, 4);
        var hollow = BlockStructure.getHollowed(cube);
        assertEquals(5 * 5 * 5 - 3 * 3 * 3, hollow.size());
        assertTrue(hollow.contains(new BlockPosition(0, 2, 2)));
        assertTrue(!hollow.contains(new BlockPosition(2, 2, 2)));
        // Hollowing a surface again changes nothing: every block of it has an open face.
        assertEquals(hollow, BlockStructure.getHollowed(hollow));
    }

    @Test
    void balloonedGrowsEveryBlockIntoABall() {
        var single = java.util.Set.of(BlockPosition.ZERO);
        assertEquals(1, BlockStructure.getBallooned(single, 0).size());
        assertEquals(7, BlockStructure.getBallooned(single, 1).size(), "the block and its six face neighbours");
        var ball = BlockStructure.getBallooned(single, 2);
        assertTrue(ball.contains(new BlockPosition(0, 2, 0)));
        assertTrue(!ball.contains(new BlockPosition(2, 2, 0)));
    }

    @Test
    void axisSignTreatsZeroAsPositive() {
        assertEquals(1, BlockStructure.axisSign(0));
        assertEquals(1, BlockStructure.axisSign(7));
        assertEquals(-1, BlockStructure.axisSign(-7));
    }

}
