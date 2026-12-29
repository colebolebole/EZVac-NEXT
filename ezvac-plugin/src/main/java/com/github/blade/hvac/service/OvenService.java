package com.github.blade.hvac.service;

import com.github.blade.hvac.config.OvenSettings;
import com.github.blade.hvac.model.BlockKey;
import com.github.blade.hvac.model.Oven;
import io.papermc.paper.event.server.ServerResourcesReloadedEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Furnace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.event.inventory.FurnaceSmeltEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.FurnaceInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.SmokingRecipe;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What an oven does in the world: it bakes the item in its block's top slot
 * into the result slot, stays lit while it is on, and loses heat when it is
 * opened. Its block never smelts by itself, so fuel put in it isn't burnt.
 *
 * <p>It bakes what a smoker cooks, by the smoker's own recipes (a data pack's
 * too): all food, so a convection oven bakes though a blast furnace couldn't,
 * and neither oven smelts ore. Only the temperature goes on in an unloaded
 * chunk; baking waits, as a furnace's smelting does.
 */
public final class OvenService implements Listener {
    /** How often ovens bake, in ticks. */
    static final long PERIOD_TICKS = 5L;
    /** What a furnace that isn't burning takes off its arrow each tick. */
    private static final int ARROW_FALLS = 2;
    /** What the arrow in the oven's window counts to. */
    private static final int ARROW = 200;

    private final Plugin plugin;
    private final HvacRegistry registry;
    private final ClimateUnitService units;
    private final DisplayService displays;
    /** What each oven was last baking, so that a swapped item starts from raw. */
    private final Map<Oven, ItemStack> inside = new WeakHashMap<>();
    private long ticks;
    /** Every smoking recipe; read when first needed, and again after a data pack reload. */
    private List<SmokingRecipe> recipes;

    public OvenService(Plugin plugin, HvacRegistry registry, ClimateUnitService units, DisplayService displays) {
        this.plugin = plugin;
        this.registry = registry;
        this.units = units;
        this.displays = displays;
    }

    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    private void tick() {
        boolean bakes = ++ticks % PERIOD_TICKS == 0;
        for (Oven oven : registry.ovens()) {
            // Between bakes only an open oven's arrow needs anything, or it would slide back.
            if (!bakes && !oven.doorOpen()) continue;
            Furnace furnace = furnace(oven);
            if (furnace == null) {
                oven.rest();
                continue;
            }
            if (!bakes) {
                showArrow(oven, furnace);
                continue;
            }
            oven.showLit(oven.switchedOn());
            // Lit by its own fuel before it was an oven: it would smelt by itself.
            if (furnace.getBurnTime() > 0) furnace.setBurnTime((short) 0);
            bake(oven, furnace);
            if (oven.doorOpen()) showArrow(oven, furnace);
        }
    }

    /** The arrow in the oven's window, for whoever has it open. */
    private static void showArrow(Oven oven, Furnace furnace) {
        int shown = (int) Math.round(oven.progress() * ARROW);
        furnace.setCookTimeTotal(ARROW);
        furnace.setCookTime((short) (shown == 0 ? 0 : Math.min(ARROW, shown + ARROW_FALLS)));
    }

    private void bake(Oven oven, Furnace furnace) {
        OvenSettings settings = units.climate().ovens();
        FurnaceInventory inventory = furnace.getInventory();
        ItemStack raw = inventory.getSmelting();
        if (raw == null || raw.isEmpty()) {
            inside.remove(oven);
            oven.startOver();
            oven.rest();
            return;
        }
        ItemStack before = inside.get(oven);
        if (before == null || !before.isSimilar(raw)) {
            // Nothing known before: just loaded, so what was half done still is.
            if (before != null) oven.startOver();
            inside.put(oven, raw.asOne());
        }
        SmokingRecipe recipe = recipeFor(raw);
        ItemStack baked = recipe == null ? null : recipe.getResult();
        if (baked == null || baked.isEmpty() || !fits(inventory.getResult(), baked)) {
            oven.rest();
            return;
        }
        // A smoker takes half as long as a furnace over the same food.
        if (oven.bake(PERIOD_TICKS, recipe.getCookingTime() * 2, settings)) finish(oven, furnace, recipe, raw, baked);
    }

    /**
     * One item is done. Other plugins hear of it as of any furnace's, and may
     * change what comes out or cancel it, when the item stays and bakes again.
     */
    private void finish(Oven oven, Furnace furnace, SmokingRecipe recipe, ItemStack raw, ItemStack baked) {
        FurnaceSmeltEvent event = new FurnaceSmeltEvent(furnace.getBlock(), raw.clone(), baked, recipe);
        ItemStack source = raw.asOne();
        if (!event.callEvent()) return;
        // A listener may have removed the oven or emptied it.
        if (registry.ovenAt(oven.part()) != oven || furnace(oven) == null) return;
        FurnaceInventory inventory = furnace.getInventory();
        ItemStack left = inventory.getSmelting(), result = inventory.getResult(), made = event.getResult();
        if (left == null || !left.isSimilar(source)) return;
        if (made != null && !made.isEmpty()) {
            if (!fits(result, made)) return;
            inventory.setResult(result == null || result.isEmpty() ? made
                    : result.asQuantity(result.getAmount() + made.getAmount()));
        }
        inventory.setSmelting(left.getAmount() > 1 ? left.asQuantity(left.getAmount() - 1) : null);
        // Taking the food out gives its experience, as from any furnace.
        furnace.setRecipeUsedCount(recipe, furnace.getRecipeUsedCount(recipe.getKey()) + 1);
    }

    private static boolean fits(ItemStack result, ItemStack baked) {
        return result == null || result.isEmpty()
                || result.isSimilar(baked) && result.getAmount() + baked.getAmount() <= result.getMaxStackSize();
    }

    private SmokingRecipe recipeFor(ItemStack raw) {
        if (recipes == null) {
            recipes = new ArrayList<>();
            for (Iterator<Recipe> all = Bukkit.recipeIterator(); all.hasNext(); )
                if (all.next() instanceof SmokingRecipe smoking) recipes.add(smoking);
        }
        for (SmokingRecipe recipe : recipes) if (recipe.getInputChoice().test(raw)) return recipe;
        return null;
    }

    @EventHandler
    public void onReload(ServerResourcesReloadedEvent event) { recipes = null; }

    /** The live furnace of an oven, or null while its chunk is unloaded or its block is gone. */
    private static Furnace furnace(Oven oven) {
        if (!oven.part().isChunkLoaded()) return null;
        Location location = oven.part().location();
        if (location == null || location.getBlock().getType() != oven.partMaterial()) return null;
        return location.getBlock().getState(false) instanceof Furnace furnace ? furnace : null;
    }

    /** An oven is electric: its block burns no fuel and smelts nothing by itself. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBurn(FurnaceBurnEvent event) {
        if (registry.hasClimateUnits() && registry.ovenAt(BlockKey.of(event.getBlock().getLocation())) != null)
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        Oven oven = of(event.getInventory());
        if (oven == null) return;
        oven.opened(units.airAround(oven), units.climate().ovens());
        registry.markDirty();
        displays.refreshClimateUnit(oven, true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        Oven oven = of(event.getInventory());
        if (oven == null) return;
        oven.closed();
        displays.refreshClimateUnit(oven, true);
    }

    private Oven of(Inventory inventory) {
        if (!(inventory instanceof FurnaceInventory) || !registry.hasClimateUnits()
                || inventory.getLocation() == null) return null;
        return registry.ovenAt(BlockKey.of(inventory.getLocation()));
    }
}
