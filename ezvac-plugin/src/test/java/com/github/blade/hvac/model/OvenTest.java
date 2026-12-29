package com.github.blade.hvac.model;

import com.github.blade.hvac.config.OvenSettings;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Ovens: a furnace is a conventional one, a blast furnace a convection one. */
class OvenTest {
    private static final UUID WORLD = UUID.randomUUID();
    private static final OvenSettings SETTINGS = OvenSettings.defaults();
    private static final long CYCLE = 20L;
    private static final BlockKey SIGN = new BlockKey(WORLD, 1, 65, 0), BLOCK = new BlockKey(WORLD, 0, 66, 0),
            IRON = new BlockKey(WORLD, 0, 65, 0);

    private static Oven oven(boolean convection, int setpointF) {
        Oven oven = new Oven(SIGN, IRON, BLOCK, "kitchen", convection, setpointF);
        oven.setPowered(true);
        return oven;
    }

    private static int ticksToReach(Oven oven, double wantedF) {
        for (int ticks = 0; ticks < 10_000; ticks += (int) CYCLE) {
            if (oven.insideF() >= wantedF) return ticks;
            oven.step(70.0, CYCLE, SETTINGS);
        }
        return fail("never reached " + wantedF + ": " + oven.insideF());
    }

    private static void preheat(Oven oven) {
        for (int i = 0; i < 200; i++) oven.step(70.0, CYCLE, SETTINGS);
    }

    private static int ticksToBake(Oven oven) {
        int ticks = 0;
        do ticks += 5; while (!oven.bake(5, 200, SETTINGS));
        return ticks;
    }

    @Test
    void theBlockDecidesWhichItIs() {
        assertEquals(ClimateUnit.Kind.OVEN, oven(false, 350).kind());
        assertEquals(Material.FURNACE, oven(false, 350).partMaterial());
        assertEquals(ClimateUnit.Kind.CONVECTION_OVEN, oven(true, 350).kind());
        assertEquals(Material.BLAST_FURNACE, oven(true, 350).partMaterial());
        assertEquals(Material.IRON_BLOCK, oven(true, 350).unitMaterial());
        assertFalse(Oven.isOvenBlock(Material.SMOKER));
    }

    @Test
    void aNewOneIsOffAndStaysCold() {
        Oven oven = new Oven(SIGN, IRON, BLOCK, "kitchen", false, 350);
        preheat(oven);
        assertEquals("Off", oven.activity());
        assertEquals(70.0, oven.insideF(), 1e-9);
        assertEquals(0.0, oven.bakeRate(SETTINGS));
    }

    @Test
    void aConvectionOvenPreheatsSoonerButWarmsTheRoomMore() {
        Oven plain = oven(false, 350), fan = oven(true, 350);
        int plainTicks = ticksToReach(plain, 350), fanTicks = ticksToReach(fan, 350);
        assertTrue(fanTicks < plainTicks * 0.75, fanTicks + " vs " + plainTicks);
        assertTrue(fan.heatFPerHour(SETTINGS) * fanTicks > plain.heatFPerHour(SETTINGS) * plainTicks,
                "more heat in the room, even over its shorter preheat");
    }

    @Test
    void bothHoldTheirSetpointAcrossTheRange() {
        for (boolean convection : new boolean[] {false, true})
            for (int setpoint : new int[] {200, 350, 500}) {
                Oven oven = oven(convection, setpoint);
                oven.step(70.0, CYCLE, SETTINGS);
                assertEquals("Preheating", oven.activity());
                preheat(oven);
                for (int i = 0; i < 200; i++) {
                    oven.step(70.0, CYCLE, SETTINGS);
                    assertTrue(oven.insideF() <= setpoint + 1e-9, "never past it: " + oven.insideF());
                    assertTrue(oven.insideF() >= setpoint - SETTINGS.hysteresisF() - 10, "held: " + oven.insideF());
                }
                assertEquals("Ready", oven.activity());
            }
    }

    @Test
    void onceHotItsElementSeldomComesOn() {
        for (boolean convection : new boolean[] {false, true}) {
            Oven oven = oven(convection, 350);
            preheat(oven);
            int starts = 0, on = 0, cycles = 500;   // ten in-game hours
            for (int i = 0; i < cycles; i++) {
                if (oven.step(70.0, CYCLE, SETTINGS) && oven.running()) starts++;
                if (oven.running()) on++;
            }
            assertTrue(starts >= 1 && starts <= 17, "at most every 30 seconds or so: " + starts);
            assertTrue(on < cycles * 0.1, "on under a tenth of the time: " + on);
        }
    }

    @Test
    void itBakesFasterTheHotterItIsAndFasterStillWithAFan() {
        Oven warm = oven(false, 200), plain = oven(false, 350), hot = oven(false, 500), fan = oven(true, 350);
        for (Oven each : new Oven[] {warm, plain, hot, fan}) preheat(each);
        assertEquals(0.0, warm.bakeRate(SETTINGS), "200 F only keeps food warm");
        int plainTicks = ticksToBake(plain), hotTicks = ticksToBake(hot), fanTicks = ticksToBake(fan);
        assertEquals(200, plainTicks, 20, "a furnace's pace at 350 F");
        assertEquals(100, hotTicks, 10, "a smoker's at 500 F");
        assertTrue(fanTicks < plainTicks * 0.75, fanTicks + " vs " + plainTicks);
        assertTrue(fan.baking());
        assertEquals("Baking", fan.activity());
        fan.rest();
        assertEquals("Ready", fan.activity());
    }

    @Test
    void openingItLetsHeatOutOnce() {
        Oven oven = oven(false, 350);
        preheat(oven);
        double before = oven.insideF();
        oven.opened(70.0, SETTINGS);
        assertEquals(before - (before - 70.0) * SETTINGS.doorShare(), oven.insideF(), 1e-9);
        assertEquals("Door open", oven.activity());
        double after = oven.insideF();
        oven.closed();
        oven.opened(70.0, SETTINGS);
        assertEquals(after, oven.insideF(), 1e-9, "straight after, there's no hot air left to spill");
    }

    @Test
    void outOfReachItHoldsAndItsElementStops() {
        Oven oven = oven(false, 350);
        oven.step(70.0, CYCLE, SETTINGS);
        double before = oven.insideF();
        assertTrue(oven.step(Double.NaN, CYCLE, SETTINGS));
        assertFalse(oven.running());
        assertEquals(before, oven.insideF());
    }

    @Test
    void itIsSavedAsItWas() {
        for (boolean convection : new boolean[] {false, true}) {
            Oven oven = oven(convection, 425);
            preheat(oven);
            oven.bake(20, 200, SETTINGS);
            Map<String, Object> saved = oven.toMap();
            Oven loaded = Oven.fromMap(saved);
            assertEquals(saved, loaded.toMap());
            assertEquals(oven.kind(), loaded.kind());
            assertEquals(IRON, loaded.unit());
            assertEquals(BLOCK, loaded.part());
            assertEquals(425, loaded.setpoint());
            assertTrue(loaded.powered());
            assertEquals(oven.insideF(), loaded.insideF());
            assertTrue(loaded.progress() > 0.0);
        }
    }

    @Test
    void itsSetpointStaysInRange() {
        Oven oven = oven(false, 350);
        oven.setSetpoint(900);
        assertEquals(OvenSettings.MAXIMUM_F, oven.setpoint());
        oven.setSetpoint(0);
        assertEquals(OvenSettings.MINIMUM_F, oven.setpoint());
    }
}
