<p align="center">
  <img src="docs/images/icon.png" width="128" alt="A Minecraft bee flying against a blue sky">
</p>

# Beetastic

One vanilla bee, many honeys: the flowers around the hive decide what you harvest.

**English** | [Polski](README.pl.md)

![Minecraft 26.2](https://img.shields.io/badge/Minecraft-26.2-green)
![Loader: Fabric](https://img.shields.io/badge/loader-Fabric-beige)
![Licence: MIT](https://img.shields.io/badge/licence-MIT-blue)

Beetastic is a Fabric mod that gives Minecraft's bees and honey a little more depth while keeping the vanilla feel.
There are no new bee species and no new machines. Your bees visit flowers as they always have, and the honey in the
hive takes after them. Plant cornflowers around an apiary and you get cornflower honey; mix the flowers and you get
ordinary wildflower honey.

![Honey bottles and honeycombs of the eight kinds, each in its own colour](docs/images/honey-items.png)

*Bottles and honeycombs. "vanilla" is wildflower honey; the other labels name the flower.*

![Full hives and bee nests showing honey in the colour of each variety](docs/images/honey-hives.png)

*A full hive or bee nest shows the colour of its honey, and so do the drips.*

![Full hives and bee nests with three kinds of honey, next to a hive and nest that are not full yet](docs/images/full-hives.png)

*From left to right: wildflower, dandelion and cornflower honey, then a hive and a nest that are not full yet
(level 4 of 5), so they show no honey.*

## Features

### How a variety is decided

A hive needs five deliveries of nectar to fill up, the same as in vanilla. Beetastic remembers which flower each
delivery came from:

- if at least 3 of the 5 deliveries come from one flower in the table below, the hive gives that variety;
- otherwise it gives wildflower honey, which is the ordinary vanilla honey.

### The honeys

| Honey | Flower | Effect of drinking a bottle, on top of the vanilla one | Rarity |
|---|---|---|---|
| Dandelion | Dandelion | more saturation (3.6 instead of 1.2) | common |
| Cornflower | Cornflower | Speed I, 10 s | common |
| Poppy | Poppy | resets your time without sleep: no phantoms for 3 days | common |
| Orchid | Blue Orchid | Breath of the Nautilus I, 10 s | uncommon |
| Allium | Allium | Fire Resistance I, 6 s | uncommon |
| Daisy | Oxeye Daisy | Regeneration I, 5 s | common |
| Sunflower | Sunflower | Haste I, 20 s | uncommon |

All other flowers, tulips included, give wildflower honey. Uncommon honeys have a differently coloured name. A
bottle's tooltip tells you what drinking it does.

### Harvesting

- **Glass bottle** on a full hive or nest: a bottle of that variety.
- **Shears**: honeycombs of that variety, in its colour.
- **Dispenser** with a bottle or shears: the same varieties a player would get.
- **Silk Touch**: a moved hive or nest keeps its nectar. The tooltip of a full one names the variety.

Everything else about hives, campfires, comparators and bees works as in vanilla.

### Recipes

Every variety of honey bottle and honeycomb works wherever the ordinary one does: honey block, sugar, candle, beehive,
waxing copper. Any four honeycombs, mixed ones too, make an ordinary honeycomb block.

The varieties have their own creative tab, "Beetastic", and can be found with the creative search.

### Advancements

Five advancements join the vanilla Husbandry tab:

| Advancement | How to get it |
|---|---|
| Single Origin | get a bottle or honeycomb of a flower variety |
| Honey Sommelier | drink all seven varieties (challenge, 50 experience) |
| Moving House | move a hive or nest together with its nectar |
| Honey Dreams | drink poppy honey after three days without sleep |
| Liquid Courage | drink allium honey while on fire |

## In development (0.2)

These are already implemented and come in 0.2. They are **not part of the current beta**:

- **Honey cake**, a placeable cake made from honey bottles, wheat, an egg and milk.
- **Mead**, brewed in a brewing stand from honey and wheat. Its effects last half as long as a potion's, it stacks to
  16, and every bottle brings Tipsiness: keep drinking and you will feel sick.
- **Dark honey**, from a wither rose in a flower pot, since a planted one kills the bees (except on Peaceful).

## Installation

This is a beta. **Back up your world** before using it.

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.19.3 or newer for Minecraft 26.2 (Java 25).
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for Minecraft 26.2.
3. Download Beetastic from [GitHub Releases](https://github.com/xEdziu/Beetastic/releases).
4. Put both jar files in your `mods` folder.

In multiplayer the mod has to be installed on both the server and every client.

## Compatibility

- **Sodium** 0.9.4: tested.
- **Resource packs** that change the colours of honey can hide the differences between varieties, which may then look
  like ordinary honey.
- **Flowers from other mods** give wildflower honey.
- **Shaders**: not tested.

## For developers

You need JDK 25. Commands for PowerShell, with `JAVA_HOME` pointing at JDK 25:

```powershell
.\gradlew.bat build                           # build the mod; includes the server game tests
.\gradlew.bat runGameTest                     # server tests, no window
.\gradlew.bat runGameTest -PnaturalTests      # also the tests with real bees and phantoms (slower, random)
.\gradlew.bat runClientGameTest               # client test, opens a game window; not part of build
.\gradlew.bat runClientGameTest -Psodium      # the same with Sodium, for testing only
```

The client test saves screenshots to `build/run/clientGameTest/screenshots/`.

## Bug reports

Please use [GitHub Issues](https://github.com/xEdziu/Beetastic/issues).

## Use of AI

AI was used to develop this mod. I do not plan to publish it to any site with Minecraft mods, such as CurseForge or
Modrinth.

## Licence

The code of Beetastic and the mod's own art are released under the MIT licence, see [LICENSE](LICENSE). The icon and
the screenshots show Minecraft content, which belongs to Mojang and is not covered by that licence. Apart from the
picture in the icon, the mod does not include Minecraft textures.

This is not an official Minecraft product. It is not approved by or associated with Mojang or Microsoft.
