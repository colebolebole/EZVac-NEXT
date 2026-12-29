# Ovens

An oven bakes food at the temperature you set, with no fuel, and warms the kitchen while it does. The block it's built from decides which kind it is.

| | Build | Preheats to 350 °F | Bakes, at 350 °F | Warms the room |
|---|---|---|---|---|
| **Oven** (conventional) | a **furnace** on an iron block | in about 30 seconds | at a furnace's pace | a little |
| **Convection oven** | a **blast furnace** on an iron block | in about 20 seconds | 1.5 times as fast | twice as much while it heats, and its fan hums |

So the convection oven is the better cook, and the harder one on your AC. A furnace is cheap and gentle on a small kitchen.

## Building one

1. Place an **iron block** and put a **sign on its side**. Put a **furnace** or a **blast furnace** on top of the iron block.
2. Look at the sign and run `/hvac create oven [label]`.
3. A new oven is **off**. Sneak-click the sign to switch it on; click it for the temperature, 25 °F a step.

Breaking the sign, the iron block or the furnace removes the oven; what was in it drops, as from any furnace.

## Baking

Put raw food in the **top slot**; it comes out in the result slot, with its usual experience. In a blast furnace, place it there by hand or with a hopper: shift-clicking doesn't work, since Minecraft doesn't think a blast furnace takes food.

- **It bakes what a smoker cooks,** data packs' recipes included. It never smelts ore, and never burns fuel, so leave the fuel slot empty.
- **The hotter, the faster:** nothing at 200 °F (that only keeps warm), a furnace's pace at 350 °F, a smoker's at 500 °F. Food never burns.
- **You needn't wait for it to preheat:** it starts baking, slowly, once it's past 200 °F.
- **Switched off, it goes on baking** on the heat it has left, slower and slower: from 350 °F it takes about eight minutes to cool to 200 °F.
- **Opening it lets heat out,** a little at once, and more while it stands open. A convection oven gets it back sooner.

Its sign shows the inside, the setpoint, how far the food is, and whether it's **Preheating**, **Baking**, **Ready**, **Door open** or **Off**. `/hvac info` also says how fast it bakes.

## The kitchen

While its element is on, an oven adds heat to its system's room: 3 °F an in-game hour, a convection oven 6, less in a bigger room. Its walls hold heat well: at 350 °F the element comes on for a second or two about every half a minute, so nearly all of the heat comes from preheating. Ovens are electric: a lit one makes no smoke, unlike an ordinary furnace.

In an unloaded chunk an oven keeps its temperature going, but baking waits, as any furnace's does.

Every number is under [`ovens:`](configuration.md#ovens) in `config.yml`. Each kind can be switched off server-wide in [quick settings](screens-and-menus.md#devices).
