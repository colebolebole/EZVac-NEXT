package com.github.blade.hvac.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.function.Consumer;

/**
 * Ovens: how they heat their inside, how the door lets it out, and how much
 * of their heat ends up in the room. A conventional oven is a furnace block;
 * a convection oven, a blast furnace block, has a fan: it preheats sooner and
 * bakes faster, but blows more heat into the kitchen.
 *
 * @param defaultF         a new oven's setpoint (200 to 500 F)
 * @param preheatFPerHour  how fast a conventional oven's element heats its inside, F per in-game hour
 * @param convectionPreheatFPerHour the same for a convection oven
 * @param convectionSpeed  how many times faster a convection oven bakes at the same temperature
 * @param leakPerHour      the share of the gap to the room its inside closes per in-game hour, shut
 * @param doorShare        the share of that gap lost at once when it is opened after standing shut
 * @param doorLeakFactor   how many times faster it loses heat while it stands open
 * @param hysteresisF      its element starts this far below its setpoint and runs up to it
 * @param heatFPerHour     what a conventional oven adds to its room while its element is on, F per in-game
 *                         hour, at the reference size
 * @param convectionHeatFPerHour the same for a convection oven
 * @param referenceCells   the room size those are for; a bigger room warms less
 */
public record OvenSettings(boolean enabled, int defaultF, double preheatFPerHour, double convectionPreheatFPerHour,
                           double convectionSpeed, double leakPerHour, double doorShare, double doorLeakFactor,
                           double hysteresisF, double heatFPerHour, double convectionHeatFPerHour,
                           int referenceCells) {
    public static final int MINIMUM_F = 200, MAXIMUM_F = 500;

    public OvenSettings {
        if (defaultF < MINIMUM_F || defaultF > MAXIMUM_F)
            throw new IllegalArgumentException("ovens.default-f must be 200-500");
        positive("ovens.preheat-f-per-minecraft-hour", preheatFPerHour);
        positive("ovens.convection.preheat-f-per-minecraft-hour", convectionPreheatFPerHour);
        positive("ovens.convection.speed", convectionSpeed);
        fraction("ovens.leak-per-minecraft-hour", leakPerHour);
        fraction("ovens.door-share", doorShare);
        if (!Double.isFinite(doorLeakFactor) || doorLeakFactor < 1.0)
            throw new IllegalArgumentException("ovens.door-leak-factor must be at least 1");
        nonNegative("ovens.hysteresis-f", hysteresisF);
        nonNegative("ovens.heat-f-per-minecraft-hour", heatFPerHour);
        nonNegative("ovens.convection.heat-f-per-minecraft-hour", convectionHeatFPerHour);
        if (referenceCells < 1) throw new IllegalArgumentException("ovens.reference-cells must be positive");
    }

    public static OvenSettings defaults() {
        return new OvenSettings(true, 350, 600.0, 900.0, 1.5, 0.08, 0.05, 10.0, 15.0, 3.0, 6.0, 1_500);
    }

    /** Reads the section; a bad value warns and the whole section keeps its defaults. */
    public static OvenSettings load(FileConfiguration config, Consumer<String> warn) {
        OvenSettings d = defaults();
        try {
            return new OvenSettings(config.getBoolean("ovens.enabled", d.enabled),
                    config.getInt("ovens.default-f", d.defaultF),
                    config.getDouble("ovens.preheat-f-per-minecraft-hour", d.preheatFPerHour),
                    config.getDouble("ovens.convection.preheat-f-per-minecraft-hour", d.convectionPreheatFPerHour),
                    config.getDouble("ovens.convection.speed", d.convectionSpeed),
                    config.getDouble("ovens.leak-per-minecraft-hour", d.leakPerHour),
                    config.getDouble("ovens.door-share", d.doorShare),
                    config.getDouble("ovens.door-leak-factor", d.doorLeakFactor),
                    config.getDouble("ovens.hysteresis-f", d.hysteresisF),
                    config.getDouble("ovens.heat-f-per-minecraft-hour", d.heatFPerHour),
                    config.getDouble("ovens.convection.heat-f-per-minecraft-hour", d.convectionHeatFPerHour),
                    config.getInt("ovens.reference-cells", d.referenceCells));
        } catch (IllegalArgumentException invalid) {
            warn.accept(invalid.getMessage() + "; every oven setting uses its default until it is fixed.");
            return d;
        }
    }

    private static void positive(String name, double value) {
        if (!Double.isFinite(value) || value <= 0.0) throw new IllegalArgumentException(name + " must be above 0");
    }

    private static void nonNegative(String name, double value) {
        if (!Double.isFinite(value) || value < 0.0) throw new IllegalArgumentException(name + " must not be negative");
    }

    private static void fraction(String name, double value) {
        if (!Double.isFinite(value) || value < 0.0 || value > 1.0)
            throw new IllegalArgumentException(name + " must be 0-1");
    }
}
