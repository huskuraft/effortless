package dev.huskuraft.effortless.building.config.universal;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.building.config.universal.TransformerConfigSerializer.ItemChanceConfigSerializer;

class ItemChanceConfigTest {

    /** Entries written before items could carry data, and plain picks, have none. */
    @Test
    void emptyDataIsNoData() {
        assertNull(ItemChanceConfigSerializer.decodeData(""));
        assertNull(ItemChanceConfigSerializer.decodeData(null));
    }

    /** A hand-edited or damaged value places the plain item instead of failing to load the config. */
    @Test
    void damagedDataIsNoData() {
        assertNull(ItemChanceConfigSerializer.decodeData("not base64!"));
    }

}
