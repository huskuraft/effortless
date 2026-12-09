package dev.huskuraft.effortless.session.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import dev.huskuraft.effortless.session.config.serializer.SessionConfigSerializer.GlobalConstraintConfigSerializer;
import dev.huskuraft.effortless.session.config.serializer.SessionConfigSerializer.PlayerConstraintConfigSerializer;
import dev.huskuraft.universal.api.nightconfig.core.Config;

class ConstraintConfigSerializerTest {

    private static ConstraintConfig loadGlobal(String key, Object value) {
        var config = GlobalConstraintConfigSerializer.INSTANCE.serialize(ConstraintConfig.DEFAULT);
        config.set(key, value);
        return GlobalConstraintConfigSerializer.INSTANCE.deserialize(config);
    }

    // #258: more than the maximum used to give back the default, 10,000
    @Test
    void limitAboveTheMaximumIsClampedNotReset() {
        assertEquals(ConstraintConfig.MAX_BLOCK_PLACE_VOLUME_RANGE_END, loadGlobal("maxBlockPlaceVolume", 1_000_000_000).maxBlockPlaceVolume());
        assertEquals(ConstraintConfig.MAX_BLOCK_BREAK_VOLUME_RANGE_END, loadGlobal("maxBlockBreakVolume", 1_000_000_000).maxBlockBreakVolume());
        assertEquals(ConstraintConfig.MAX_REACH_DISTANCE_RANGE_END, loadGlobal("maxReachDistance", 99_999).maxReachDistance());
        assertEquals(ConstraintConfig.ITEM_PICKUP_DISTANCE_RANGE_END, loadGlobal("itemPickupDistance", 999).itemPickupDistance());
    }

    // TOML hands numbers past int over as a Long
    @Test
    void longValuesAreClamped() {
        assertEquals(ConstraintConfig.MAX_BLOCK_PLACE_VOLUME_RANGE_END, loadGlobal("maxBlockPlaceVolume", 5_000_000_000L).maxBlockPlaceVolume());
        assertEquals(500_000, loadGlobal("maxBlockPlaceVolume", 500_000L).maxBlockPlaceVolume());
    }

    @Test
    void valuesInRangeAreKept() {
        assertEquals(500_000, loadGlobal("maxBlockPlaceVolume", 500_000).maxBlockPlaceVolume());
        assertEquals(0, loadGlobal("maxBlockPlaceVolume", -5).maxBlockPlaceVolume(), "clamped up to the minimum");
    }

    // a file from 3.4.0 keeps its values and gets the defaults for the keys added since
    @Test
    void oldFileKeepsItsValues() {
        var config = Config.inMemory();
        config.set("allowBreakBlocks", false);
        config.set("maxReachDistance", 64);
        var loaded = GlobalConstraintConfigSerializer.INSTANCE.deserialize(config);
        assertEquals(false, loaded.allowBreakBlocks());
        assertEquals(64, loaded.maxReachDistance());
        assertEquals(ConstraintConfig.CREATIVE_MODE_ONLY_DEFAULT, loaded.creativeModeOnly());
        assertEquals(ConstraintConfig.ALLOW_UNDO_REDO_DEFAULT, loaded.allowUndoRedo());
        assertEquals(ConstraintConfig.WHITELISTED_TAGS_DEFAULT, loaded.whitelistedTags());
        assertEquals(ConstraintConfig.ITEM_PICKUP_DISTANCE_DEFAULT, loaded.itemPickupDistance());
        assertEquals(ConstraintConfig.USE_VANILLA_PICKUP_DISTANCE_DEFAULT, loaded.useVanillaPickupDistance());
    }

    @Test
    void oldPlayerLimitsDoNotOverrideTheNewKeys() {
        var config = Config.inMemory();
        config.set("allowBreakBlocks", false);
        var loaded = PlayerConstraintConfigSerializer.INSTANCE.deserialize(config);
        assertEquals(false, loaded.allowBreakBlocks());
        assertEquals(null, loaded.creativeModeOnly());
        assertEquals(null, loaded.allowUndoRedo());
        assertEquals(null, loaded.itemPickupDistance());
        assertEquals(null, loaded.useVanillaPickupDistance());
    }

    @Test
    void playerLimitsAreClampedToo() {
        var config = Config.inMemory();
        config.set("maxBlockPlaceVolume", 1_000_000_000);
        assertEquals(ConstraintConfig.MAX_BLOCK_PLACE_VOLUME_RANGE_END, PlayerConstraintConfigSerializer.INSTANCE.deserialize(config).maxBlockPlaceVolume());
    }

}
