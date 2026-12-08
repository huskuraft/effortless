package dev.huskuraft.effortless.building.clipboard;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;

import org.junit.jupiter.api.Test;

import dev.huskuraft.universal.api.math.Vector3i;

class LitematicReaderTest {

    // bit by bit, as Litematica lays them out: entry i takes bits i * bits to (i + 1) * bits - 1 of one long stream
    private static long[] pack(int[] values, int bits) {
        var data = new long[(int) (((long) values.length * bits + 63) / 64)];
        for (var i = 0; i < values.length; i++) {
            for (var bit = 0; bit < bits; bit++) {
                if ((values[i] >> bit & 1) != 0) {
                    var position = (long) i * bits + bit;
                    data[(int) (position >> 6)] |= 1L << (position & 63);
                }
            }
        }
        return data;
    }

    @Test
    void readsEveryEntryForEveryWidth() {
        var random = new Random(42);
        for (var bits = 2; bits <= 16; bits++) {
            var values = new int[1000];
            for (var i = 0; i < values.length; i++) {
                values[i] = random.nextInt(1 << bits);
            }
            var data = pack(values, bits);
            for (var i = 0; i < values.length; i++) {
                assertEquals(values[i], LitematicReader.getEntry(data, bits, i), "bits " + bits + ", entry " + i);
            }
        }
    }

    // 5 bits: entry 12 takes bits 60 to 64, the last four of the first long and the first of the second
    @Test
    void readsAnEntrySpanningTwoLongs() {
        var data = new long[]{0b1011L << 60, 0b1L};
        assertEquals(0b11011, LitematicReader.getEntry(data, 5, 12));
    }

    @Test
    void usesAtLeastTwoBits() {
        assertEquals(2, LitematicReader.getBits(1));
        assertEquals(2, LitematicReader.getBits(2));
        assertEquals(2, LitematicReader.getBits(4));
        assertEquals(3, LitematicReader.getBits(5));
        assertEquals(4, LitematicReader.getBits(16));
        assertEquals(5, LitematicReader.getBits(17));
    }

    @Test
    void keepsThePositionForPositiveSizes() {
        assertEquals(new Vector3i(10, 64, 5), LitematicReader.getMinCorner(new Vector3i(10, 64, 5), new Vector3i(3, 2, 1)));
    }

    @Test
    void movesBackAlongNegativeSizes() {
        assertEquals(new Vector3i(8, 63, 5), LitematicReader.getMinCorner(new Vector3i(10, 64, 5), new Vector3i(-3, -2, -1)));
    }

}
