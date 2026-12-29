package com.github.blade.hvac.service;

import com.github.blade.hvac.config.HvacSettings;
import com.github.blade.hvac.model.BlockKey;
import com.github.blade.hvac.model.Oven;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Ovens in hvac.yml and in the registry's lookups. */
class OvenRegistryTest {
    private static final UUID WORLD = UUID.fromString("0b6c3f0e-6a77-4f3e-9d6b-2f1c9a7e4d10");

    @TempDir Path folder;

    @Test
    void bothKindsAreFoundSavedAndRemoved() {
        HvacRegistry registry = new HvacRegistry(new TestHost(folder.toFile()), HvacSettings.defaults());
        BlockKey furnace = new BlockKey(WORLD, 0, 64, 0), blast = new BlockKey(WORLD, 5, 64, 0);
        registry.addClimateUnit(new Oven(new BlockKey(WORLD, 0, 63, 1), new BlockKey(WORLD, 0, 63, 0), furnace, "old", false, 350));
        registry.addClimateUnit(new Oven(new BlockKey(WORLD, 5, 63, 1), new BlockKey(WORLD, 5, 63, 0), blast, "new", true, 425));
        assertTrue(registry.hasClimateUnits());
        assertEquals(HvacRegistry.DeviceKind.OVEN, registry.deviceKind(furnace));
        assertThrows(RuntimeException.class, () -> registry.addClimateUnit(
                new Oven(new BlockKey(WORLD, 9, 63, 1), new BlockKey(WORLD, 9, 63, 0), furnace, "again", false, 350)), "one oven to a block");
        assertNull(registry.indexDiscrepancy());
        registry.save(true);

        HvacRegistry loaded = new HvacRegistry(new TestHost(folder.toFile()), HvacSettings.defaults());
        loaded.load();
        assertEquals(2, loaded.climateUnits().size());
        assertFalse(loaded.ovenAt(furnace).convection());
        assertTrue(loaded.ovenAt(blast).convection());
        assertSame(loaded.ovenAt(blast), loaded.ovenAt(new BlockKey(WORLD, 5, 63, 0)), "its iron block too");
        assertEquals(425, loaded.ovenAt(blast).setpoint());
        assertNull(loaded.refrigeratorAt(blast));
        assertNotNull(loaded.removeClimateUnit(blast));
        assertNull(loaded.ovenAt(blast));
        assertNull(loaded.indexDiscrepancy());
    }
}
