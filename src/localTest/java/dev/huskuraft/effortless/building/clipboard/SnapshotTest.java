package dev.huskuraft.effortless.building.clipboard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.core.BlockPosition;

class SnapshotTest {

    private static BlockData block(int x, int y, int z) {
        return new BlockData(BlockPosition.at(x, y, z), null, null);
    }

    @Test
    void volumeCountsTheBox() {
        assertEquals(24, new Snapshot("", 0, List.of(block(0, 0, 0), block(1, 2, 3))).volume());
    }

    // #264: blocks spread far apart overflowed int and passed the volume limits
    @Test
    void farApartBlocksCountAsTheMostPossible() {
        assertEquals(Integer.MAX_VALUE, new Snapshot("", 0, List.of(block(0, 0, 0), block(1_999_999, 39, 39))).volume());
    }

}
