package com.github.blade.hvac.api;

/**
 * What an oven is doing beyond a climate unit's view (API 1.15). Its inside
 * and setpoint are the view's own {@code insideF} and {@code setpoint}, and
 * the view's {@code RUNNING} means only that its element is on: a hot oven
 * mostly bakes with it off. When something finishes, EZvac fires Bukkit's
 * {@code FurnaceSmeltEvent} for its block.
 *
 * @param baking   whether something in it is baking now
 * @param progress how far the item in it has baked, 0 to 1; kept while it is too cool to bake
 * @param doorOpen whether anyone has it open
 * @since 1.15
 */
public record OvenView(boolean baking, double progress, boolean doorOpen) {}
