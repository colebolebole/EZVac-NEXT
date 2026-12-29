package com.github.blade.hvac.model;

import com.github.blade.hvac.config.ClimateSettings;
import com.github.blade.hvac.config.OvenSettings;
import com.github.blade.hvac.simulation.ThermalModel;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Lightable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An oven: an iron block with the control sign on its side and a furnace or a
 * blast furnace on top. A
 * furnace is a conventional oven; a blast furnace is a convection oven, whose
 * fan preheats it sooner and bakes faster, and blows more heat into the room.
 * Electric, like the rest of EZvac: it burns no fuel and makes no smoke. Its
 * element heats the inside to a setpoint in F, and it bakes whatever a smoker
 * would cook, faster the hotter it is.
 *
 * <p>The model is pure, so it can be tested without a server; its block and
 * inventory are {@code OvenService}'s.
 */
public final class Oven extends ClimateUnit {
    /** Nothing bakes at or below this: the lowest setpoint only keeps food warm. */
    public static final double BAKES_ABOVE_F = 200.0;
    /** At this it bakes as fast as a furnace smelts. */
    public static final double FURNACE_PACE_F = 350.0;
    /** Further below its setpoint than this while heating, it is preheating. */
    static final double PREHEATING_BELOW_F = 25.0;
    /** Its setpoint's step on its screen and in its menu. */
    public static final int STEP_F = 25;

    private final boolean convection;
    /** Its inside, in F; NaN until first stepped, when it starts at the room's temperature. */
    private double insideF;
    /** How far the item in it has baked, 0 to 1. */
    private double progress;
    /** Whether something in it is baking right now; never saved. */
    private boolean baking;
    /** Players with it open right now; never saved. */
    private int viewers;
    /** How much hot air is ready to spill out when it is next opened, 0 to 1; as a fridge's. Never saved. */
    private double spill = 1.0;

    /** A new oven is off, as a real one is until someone turns it on. */
    public Oven(BlockKey position, BlockKey iron, BlockKey block, String label, boolean convection, int setpointF) {
        this(position, iron, block, label, convection, setpointF, false, false, Double.NaN, 0.0);
    }

    private Oven(BlockKey position, BlockKey iron, BlockKey block, String label, boolean convection, int setpointF, boolean powered,
                 boolean running, double insideF, double progress) {
        super(position, iron, block, label, setpointF, powered, running, Double.NaN);
        this.convection = convection;
        this.insideF = insideF;
        this.progress = Math.max(0.0, Math.min(1.0, progress));
    }

    /** Whether this block makes an oven. */
    public static boolean isOvenBlock(Material material) {
        return material == Material.FURNACE || material == Material.BLAST_FURNACE;
    }

    public boolean convection() { return convection; }
    @Override public Kind kind() { return convection ? Kind.CONVECTION_OVEN : Kind.OVEN; }
    /** Its furnace or blast furnace, on top of the iron block. */
    @Override public Material partMaterial() { return convection ? Material.BLAST_FURNACE : Material.FURNACE; }
    @Override protected int minimumSetpoint() { return OvenSettings.MINIMUM_F; }
    @Override protected int maximumSetpoint() { return OvenSettings.MAXIMUM_F; }

    public double insideF() { return insideF; }
    public double progress() { return progress; }
    public boolean baking() { return baking; }
    public boolean doorOpen() { return viewers > 0; }

    /** It works by its own inside, never by humidity: see {@link #step}. */
    @Override
    public boolean control(double humidity, ClimateSettings settings) { return false; }

    /** What its element adds to its room's air while on, F per in-game hour at the reference size. */
    public double heatFPerHour(OvenSettings settings) {
        return convection ? settings.convectionHeatFPerHour() : settings.heatFPerHour();
    }

    /** It was opened: hot air spills out, less if it was opened only a moment ago. */
    public void opened(double roomF, OvenSettings settings) {
        viewers++;
        if (Double.isFinite(roomF) && Double.isFinite(insideF))
            insideF += (roomF - insideF) * settings.doorShare() * spill;
        spill = 0.0;
    }

    public void closed() {
        if (viewers > 0) viewers--;
    }

    /**
     * One step: its element starts {@code hysteresisF} below its setpoint and
     * runs up to it, and its inside closes on the room, faster while open.
     *
     * @param roomF the air it stands in; NaN when unknown, and it holds where it was
     * @return true when whether its element is on changed
     */
    public boolean step(double roomF, long elapsedTicks, OvenSettings settings) {
        boolean was = running;
        if (!Double.isFinite(roomF)) {
            running = false;
            return was;
        }
        if (!Double.isFinite(insideF)) insideF = roomF;
        double hours = Math.max(0L, elapsedTicks) / ThermalModel.MINECRAFT_TICKS_PER_HOUR;
        running = switchedOn() && settings.enabled()
                && insideF < (running ? setpoint() : setpoint() - settings.hysteresisF());
        if (!doorOpen()) spill = Math.min(1.0, spill + hours);
        double leak = settings.leakPerHour() * (doorOpen() ? settings.doorLeakFactor() : 1.0);
        insideF += (roomF - insideF) * (1.0 - Math.exp(-leak * hours));
        if (running) {
            double rate = convection ? settings.convectionPreheatFPerHour() : settings.preheatFPerHour();
            insideF = Math.min(Math.max(insideF, setpoint()), insideF + rate * hours);
        }
        return running != was;
    }

    /**
     * How fast it bakes now, against a furnace smelting: none at 200 F, a
     * furnace's pace at 350 F, twice it at 500 F (a smoker's); a convection
     * oven's fan multiplies that. Switched off, it bakes on what heat is left.
     */
    public double bakeRate(OvenSettings settings) {
        if (!settings.enabled() || !Double.isFinite(insideF)) return 0.0;
        double pace = (insideF - BAKES_ABOVE_F) / (FURNACE_PACE_F - BAKES_ABOVE_F);
        return Math.max(0.0, Math.min(2.0, pace)) * (convection ? settings.convectionSpeed() : 1.0);
    }

    /**
     * Bakes the item in it for a while.
     *
     * @param furnaceTicks how long a furnace would take over it
     * @return true when it is done, and the next one starts from raw
     */
    public boolean bake(long elapsedTicks, int furnaceTicks, OvenSettings settings) {
        double rate = bakeRate(settings);
        baking = rate > 0.0;
        progress += rate * Math.max(0L, elapsedTicks) / Math.max(1, furnaceTicks);
        if (progress < 1.0) return false;
        progress = 0.0;
        return true;
    }

    /** What was baking was taken out or swapped. */
    public void startOver() { progress = 0.0; }

    /** Nothing in it can bake: it is empty, or its result slot is full. What was half done stays half done. */
    public void rest() { baking = false; }

    /** What it is doing, for its screen; an English word {@code DisplayService.word} translates. */
    public String activity() {
        if (!switchedOn()) return "Off";
        if (doorOpen()) return "Door open";
        if (running && insideF < setpoint() - PREHEATING_BELOW_F) return "Preheating";
        return baking ? "Baking" : "Ready";
    }

    /** It holds no water; a removed one is left unlit. */
    @Override
    public void setPartWater(boolean water) { if (!water) showLit(false); }

    /** Lights its block's front while it is switched on, or puts it out. Never loads a chunk. */
    public void showLit(boolean lit) {
        if (!part().isChunkLoaded()) return;
        Location location = part().location();
        if (location == null) return;
        Block block = location.getBlock();
        if (block.getType() != partMaterial() || !(block.getBlockData() instanceof Lightable data)
                || data.isLit() == lit) return;
        data.setLit(lit);
        block.setBlockData(data, false);
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        writeCommon(map, "oven");
        map.put("convection", convection);
        if (Double.isFinite(insideF)) map.put("insideF", insideF);
        if (progress > 0.0) map.put("progress", progress);
        return map;
    }

    public static Oven fromMap(Map<String, Object> map) {
        return new Oven(BlockKey.read(map, ""), BlockKey.read(map, "unit"), BlockKey.read(map, "oven"),
                text(map, "label", "Oven"), bool(map, "convection", false), (int) Math.round(number(map, "setpoint", FURNACE_PACE_F)),
                bool(map, "powered", false), bool(map, "running", false), number(map, "insideF", Double.NaN),
                number(map, "progress", 0.0));
    }
}
