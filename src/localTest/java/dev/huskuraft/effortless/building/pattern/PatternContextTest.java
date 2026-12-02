package dev.huskuraft.effortless.building.pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import dev.huskuraft.universal.api.core.Axis;
import dev.huskuraft.universal.api.core.BlockInteraction;
import dev.huskuraft.universal.api.core.BlockPosition;
import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.math.BoundingBox3d;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.math.Vector3i;

class PatternContextTest {

    private static final BoundingBox3d EVERYWHERE = BoundingBox3d.of(-1e9, -1e9, -1e9, 1e9, 1e9, 1e9);

    @Test
    void mirrorReflectsAcrossTheCentrePlane() {
        var mirror = new MirrorContext(new Vector3d(10.5, 0, 0), EVERYWHERE, Axis.X);
        assertEquals(new Vector3d(17, 3, 4), mirror.mirror(new Vector3d(4, 3, 4)));
        // A block centred on the plane maps onto itself; its neighbours swap.
        assertEquals(new BlockPosition(10, 5, 5), mirror.mirror(new BlockPosition(10, 5, 5)));
        assertEquals(new BlockPosition(11, 5, 5), mirror.mirror(new BlockPosition(9, 5, 5)));
        assertSame(Direction.EAST, mirror.mirror(Direction.WEST));
        assertSame(Direction.UP, mirror.mirror(Direction.UP));
    }

    @ParameterizedTest
    @EnumSource(Axis.class)
    void mirroringTwiceIsIdentity(Axis axis) {
        var mirror = new MirrorContext(new Vector3d(3.5, -2.5, 7.5), EVERYWHERE, axis);
        var position = new BlockPosition(-4, 9, 12);
        assertEquals(position, mirror.mirror(mirror.mirror(position)));
        var interaction = new BlockInteraction(new Vector3d(-3.5, 9.25, 12.5), Direction.NORTH, position, false);
        var twice = mirror.mirror(mirror.mirror(interaction));
        assertEquals(interaction.getBlockPosition(), twice.getBlockPosition());
        assertEquals(interaction.getDirection(), twice.getDirection());
    }

    /** The preset mirrors are meant to cover the whole world, negative coordinates included. */
    @Test
    void presetMirrorsCoverTheWholeWorld() {
        assertTrue(MirrorContext.MIRROR_X.isInBounds(new Vector3d(100, 64, 100)));
        assertTrue(MirrorContext.MIRROR_X.isInBounds(new Vector3d(-100, 64, -100)));
        assertTrue(MirrorContext.MIRROR_Y.isInBounds(new Vector3d(0, -10, 0)));
    }

    @Test
    void moveRelativeAndAbsolute() {
        var relative = MoveContext.relative(1, -2, 3);
        assertEquals(new BlockPosition(6, 3, 8), relative.move(new BlockPosition(5, 5, 5)));
        assertEquals(new Vector3i(6, 3, 8), relative.move(new Vector3i(5, 5, 5)));
        var absolute = MoveContext.absolute(new Vector3i(7, 8, 9));
        assertEquals(new BlockPosition(7, 8, 9), absolute.move(new BlockPosition(-1, -1, -1)));
        var interaction = new BlockInteraction(new Vector3d(5.5, 6, 5.25), Direction.UP, new BlockPosition(5, 5, 5), false);
        var moved = relative.move(interaction);
        assertEquals(new BlockPosition(6, 3, 8), moved.getBlockPosition());
        assertEquals(new Vector3d(6.5, 4, 8.25), moved.getPosition(), "the hit point moves with its block");
    }

}
