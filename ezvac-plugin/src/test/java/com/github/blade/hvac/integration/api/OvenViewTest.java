package com.github.blade.hvac.integration.api;

import com.github.blade.hvac.api.ClimateUnitView;
import com.github.blade.hvac.api.OvenView;
import com.github.blade.hvac.config.OvenSettings;
import com.github.blade.hvac.model.BlockKey;
import com.github.blade.hvac.model.MiniFridge;
import com.github.blade.hvac.model.Oven;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** An oven's view (API 1.15). */
class OvenViewTest {
    private static final UUID WORLD = UUID.randomUUID();
    private static final OvenSettings SETTINGS = OvenSettings.defaults();

    private static BlockKey at(int x, int y) { return new BlockKey(WORLD, x, y, 0); }

    @Test
    void anOvenShowsItsHeatItsFoodAndItsDoor() {
        for (boolean convection : new boolean[] {false, true}) {
            Oven oven = new Oven(at(1, 65), at(0, 65), at(0, 66), "kitchen", convection, 350);
            assertTrue(ApiViews.climateUnit(oven, null).insideF().isEmpty(), "before it first ran");
            oven.setPowered(true);
            for (int i = 0; i < 100; i++) oven.step(70.0, 20, SETTINGS);
            oven.bake(50, 200, SETTINGS);
            ClimateUnitView view = ApiViews.climateUnit(oven, null);
            assertEquals(convection ? ClimateUnitView.Kind.CONVECTION_OVEN : ClimateUnitView.Kind.OVEN, view.kind());
            assertEquals(oven.insideF(), view.insideF().orElseThrow());
            assertEquals(350, view.setpoint());
            assertTrue(view.cold().isEmpty());
            OvenView shown = view.oven().orElseThrow();
            assertTrue(shown.baking());
            assertEquals(oven.progress(), shown.progress());
            assertTrue(shown.progress() > 0.0);
            assertFalse(shown.doorOpen());
            oven.opened(70.0, SETTINGS);
            oven.rest();
            shown = ApiViews.climateUnit(oven, null).oven().orElseThrow();
            assertTrue(shown.doorOpen());
            assertFalse(shown.baking());
        }
    }

    @Test
    void nothingElseHasOne() {
        assertTrue(ApiViews.climateUnit(new MiniFridge(at(1, 70), at(0, 70), "desk", 37), null).oven().isEmpty());
    }
}
