package dev.huskuraft.effortless.building.config.universal;

import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.building.config.universal.TransformerConfigSerializer.ItemChanceConfigSerializer;

class ItemChanceConfigTest {

    // entries from before items carried data
    @Test
    void emptyDataIsNoData() {
        assertNull(ItemChanceConfigSerializer.decodeData(""));
        assertNull(ItemChanceConfigSerializer.decodeData(null));
    }

    // a damaged value places the plain item instead of failing the config
    @Test
    void damagedDataIsNoData() {
        assertNull(ItemChanceConfigSerializer.decodeData("not base64!"));
    }

}
