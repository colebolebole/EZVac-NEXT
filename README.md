<div align="center">

<img width="720" alt="EZvac" src="docs/assets/ezvac-animated.svg" />

# EZVac-NEXT

Heating, cooling, indoor climate and working ovens for Minecraft servers.

</div>

This is an unofficial version of [EZvac](https://github.com/EZvac-Plugin/EZvac), based on BETA 1.2 HOTFIX 1. It has everything EZvac does, plus ovens.

## Ovens

Set a temperature, put food in and it bakes. No fuel needed, and the oven warms the room it's in.

| | Oven | Convection oven |
| --- | --- | --- |
| Built from | Furnace | Blast furnace |
| Preheats to 350 °F | about 30 seconds | about 20 seconds |
| Baking speed at 350 °F | same as a furnace | 1.5 times faster |
| Heat added to the room | low | twice as much while heating |

### Build one

```text
[ furnace or blast furnace ]
[ iron block ][ sign ]
```

1. Put a sign on the side of an iron block, and a furnace or blast furnace on top.
2. Look at the sign and run `/hvac create oven [label]`.
3. Sneak-click the sign to switch the oven on.
4. Click the sign to set the temperature, from 200 to 500 °F.
5. Put raw food in the top slot.

Ovens bake anything a smoker can cook, and hotter is faster. In a blast furnace, place food by hand or with a hopper, because shift-clicking won't work.

More in [the ovens guide](docs/ovens.md).

## Everything else

- **[Heating and cooling](docs/equipment.md):** heat pumps, air conditioners, furnaces and boilers, run by thermostats
- **[Climate](docs/climate.md):** biomes, seasons, weather, wind and humidity
- **[Air quality](docs/air-quality.md):** smoke, dust and pollen, with purifiers to clean them up
- **[Refrigeration](docs/fridges-and-freezers.md):** fridges, freezers and frost
- **[Weather stations](docs/weather-stations.md):** seven-day forecasts

## Install

You need a Paper or Purpur server: Minecraft 26.1 to 26.3 on Java 25, or 1.21.1 to 1.21.11 on Java 21.

1. Download `EZVac-Next-<version>.jar` from the [releases](https://github.com/colebolebole/EZVac-NEXT/releases), or [build it](#build).
2. Put it in your server's `plugins` folder, replacing any other EZvac jar.
3. Start the server and join as an operator. EZvac walks you through setup.

The official EZvac releases don't include these ovens, so updating to one removes them from the game.

## Build

You need a Java 21 or newer JDK. Maven is downloaded for you.

```shell
./mvnw clean package
```

On Windows, use `mvnw.cmd clean package`. The plugin is written to `ezvac-plugin/target/` as `EZVac-Next-<version>.jar`.

## For addon developers

Ovens are part of the [EZvac API](docs/api.md) from version 1.15. Finished food also fires Bukkit's `FurnaceSmeltEvent`.

## Docs

[Getting started](docs/getting-started.md) · [Commands](docs/commands.md) · [Configuration](docs/configuration.md) · [Troubleshooting](docs/upgrading-and-troubleshooting.md) · [Changelog](CHANGELOG.md)

## Credits

EZvac is made by bladestech and the [EZvac contributors](https://github.com/EZvac-Plugin/EZvac/graphs/contributors). Released under the [MIT License](LICENSE).
