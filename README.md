<p align="center">
  <img src="docs/images/icon.png" width="128" alt="A Minecraft bee flying against a blue sky">
</p>

# Beetastic

One vanilla bee, many honeys: the flowers around the hive decide what you harvest.

**English** | [Polski](README.pl.md)

![Minecraft 26.2](https://img.shields.io/badge/Minecraft-26.2-green)
![Loader: Fabric](https://img.shields.io/badge/loader-Fabric-beige)
![Licence: MIT](https://img.shields.io/badge/licence-MIT-blue)
[![Total downloads](https://img.shields.io/github/downloads/xEdziu/Beetastic/total?label=downloads)](https://github.com/xEdziu/Beetastic/releases)

Beetastic is a Fabric mod that gives Minecraft's bees and honey a little more depth while keeping the vanilla feel.
There are no new bee species and no new machines. Your bees visit flowers as they always have, and the honey in the
hive takes after them. Plant cornflowers around an apiary and you get cornflower honey; mix the flowers and you get
ordinary wildflower honey. The honey can also go into a honey cake or be brewed into mead.

![The Beetastic creative tab: eight honey bottles, eight honeycombs, the honey cake, nineteen meads and the beekeeper's almanac](docs/images/honey-items.png)

*The Beetastic creative tab: bottles and honeycombs of the eight varieties, the honey cake, the meads and the
beekeeper's almanac.*

![Full hives and bee nests in the colours of nine honeys, with a hive and a nest that are not full at the right end](docs/images/honey-hives.png)

*A full hive or bee nest shows the colour of its honey, and so do the drips. From left to right: wildflower, dandelion,
cornflower, poppy, orchid, allium, daisy, sunflower and dark honey, then a hive and a nest that are not full yet.*

## Features

### How a variety is decided

A hive needs five deliveries of nectar to fill up, the same as in vanilla. Beetastic remembers which flower each
delivery came from:

- if at least 3 of the 5 deliveries come from one flower in the table below, the hive gives that variety;
- otherwise it gives wildflower honey, which is the ordinary vanilla honey.

What counts is the flower at the moment the bee finishes pollinating. Swapping or breaking it while the bee flies home
changes nothing.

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
| Dark | Wither Rose in a flower pot | removes Wither | rare |

All other flowers, tulips included, give wildflower honey. Uncommon and rare honeys have a differently coloured
name. A bottle's tooltip tells you what drinking it does.

Keep the wither rose in its pot: a planted one kills the bees (except on Peaceful).

### Harvesting

- **Glass bottle** on a full hive or nest: a bottle of that variety.
- **Shears**: honeycombs of that variety, in its colour.
- **Dispenser** with a bottle or shears: the same varieties a player would get.
- **Silk Touch**: a moved hive or nest keeps its nectar. The tooltip of a full one names the variety.

Everything else about hives, campfires, comparators and bees works as in vanilla.

### Recipes

Every variety of honey bottle and honeycomb works wherever the ordinary one does: honey block, sugar, candle, beehive,
waxing copper. Any four honeycombs, mixed ones too, make an ordinary honeycomb block.

The varieties, the honey cake and the meads have their own creative tab, "Beetastic", and can be found with the
creative search.

### Honey cake

A cake you place and eat slice by slice, like the vanilla one. Any honey works, wildflower or varietal, and the result
is always the same. The empty bottles and the bucket stay with you.

| | | |
|:-:|:-:|:-:|
| honey bottle | milk bucket | honey bottle |
| honey bottle | egg | honey bottle |
| wheat | wheat | wheat |

It has 7 slices, each restoring 3 hunger and 4.8 saturation. It does not take candles, and like any cake it does not
stack and drops nothing when broken.

![A vanilla cake next to a whole honey cake and two partly eaten ones](docs/images/honey-cake.png)

*A vanilla cake for comparison, then a honey cake: whole and partly eaten.*

### Mead

Brew a honey bottle with wheat in a brewing stand. The variety of the honey carries over to the mead. Redstone dust
then makes some meads last longer and glowstone dust makes some stronger; a mead can have one of the two, not both.

| Mead | Base | Longer (redstone) | Stronger (glowstone) |
|---|---|---|---|
| Wildflower | Luck I, 1:30 | - | - |
| Dandelion | 6 hunger and 7.2 saturation | - | 6 hunger and 12 saturation |
| Cornflower | Speed I, 1:30 | Speed I, 4:00 | Speed II, 0:45 |
| Poppy | Night Vision, 1:30, and the effect of poppy honey | Night Vision, 4:00, and the effect of poppy honey | - |
| Orchid | Breath of the Nautilus I, 1:30 | Breath of the Nautilus I, 4:00 | - |
| Allium | Fire Resistance I, 1:30 | Fire Resistance I, 4:00 | - |
| Daisy | Regeneration I, 0:22 | Regeneration I, 0:45 | Regeneration II, 0:11 |
| Sunflower | Haste I, 1:30 | Haste I, 4:00 | - |
| Dark | Resistance I, 0:45 | Resistance I, 1:30 | - |

Speed, Night Vision, Fire Resistance and Regeneration last half as long as from the matching potion, and the Luck of
wildflower mead less than that. Mead stacks to 16, can be drunk on a full stomach and leaves a glass bottle. Unlike
honey it does not cure poison, and dark mead does not remove Wither.

Every bottle also gives **Tipsiness** for one minute:

- the first bottle has no drawback;
- a second one while you are still tipsy works, but brings nausea;
- every further one does nothing good: no mead effect, only longer nausea.

Milk removes Tipsiness.

Hoppers can now put wheat into a brewing stand. If you automate potions, filter wheat out of the hopper that feeds the
ingredient slot: wheat that gets there stays and stops the stand.

### Beekeeper's almanac

A book about the mod, made from a book and any honeycomb. The recipe unlocks once you have a honeycomb or a honey
bottle. Use it to read:

- how a hive decides its variety;
- a contents page whose entries jump to their pages;
- a page for each honey: its flower, what drinking the honey does and what its mead does;
- how to harvest safely, how to brew mead, what Tipsiness does and how to bake a honey cake.

The flowers and the effects are read from the game, so changes made by a data pack show up. The almanac stacks to 16,
fits in a chiseled bookshelf and is in the "Beetastic" creative tab.

### Advancements

Seven advancements join the vanilla Husbandry tab:

| Advancement | How to get it |
|---|---|
| Single Origin | get a bottle or honeycomb of a flower variety |
| Honey Sommelier | drink all seven flower varieties; dark honey is not needed (challenge, 50 experience) |
| Moving House | move a hive or nest together with its nectar |
| Honey Dreams | drink poppy honey after three days without sleep |
| Liquid Courage | drink allium honey while on fire |
| Handle with Care | get dark honey or a dark honeycomb |
| Liquid Gold | get a bottle of mead |

## Installation

This is a beta. **Back up your world** before using it.

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.19.3 or newer for Minecraft 26.2 (Java 25).
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for Minecraft 26.2.
3. Download Beetastic from [GitHub Releases](https://github.com/xEdziu/Beetastic/releases).
4. Put both jar files in your `mods` folder.

In multiplayer the mod has to be installed on both the server and every client.

[JEI](https://modrinth.com/mod/jei) and [REI](https://modrinth.com/mod/rei) are optional; see
[Compatibility](#compatibility).

### Removing the mod

Without Beetastic, varietal bottles and honeycombs lose their variety, and mead, honey cakes and almanacs are deleted.
If you install it again, the old bottles and honeycombs look varietal but act as ordinary ones.

## Compatibility

- **Sodium** 0.9.4: tested.
- **Resource packs** that change the colours of honey can hide the differences between varieties, which may then look
  like ordinary honey.
- **Flowers from other mods** give wildflower honey.
- **Shaders**: not tested.
- **JEI** (optional, tested with 30.48.0.244): shows how to brew every mead and lists each variety of honey bottle,
  honeycomb and mead separately. Looking up what a variety is used in also shows the recipes that take any honey, mead
  of the other varieties included. The number of brewing steps shows as "?".
- **REI** (optional, tested with 26.2.820 and 26.2.821): shows how to brew every mead in its brewing category and lists
  each variety of honey bottle, honeycomb and mead separately. Looking up what a variety is used in also shows the
  recipes that take any honey, mead of the other varieties included. Besides Fabric API, REI needs
  [Architectury API](https://modrinth.com/mod/architectury-api) and
  [Cloth Config](https://modrinth.com/mod/cloth-config).

## For developers

You need JDK 25. Commands for PowerShell, with `JAVA_HOME` pointing at JDK 25:

```powershell
.\gradlew.bat build                           # build the mod; includes the server game tests
.\gradlew.bat runGameTest                     # server tests, no window
.\gradlew.bat runGameTest -PnaturalTests      # also the tests with real bees and phantoms (slower, random)
.\gradlew.bat runClientGameTest               # client test, opens a game window; not part of build
.\gradlew.bat runClientGameTest -Psodium      # the same with Sodium, for testing only
.\gradlew.bat runClientGameTest -Pjei         # the same with JEI, plus the test of the JEI plugin
.\gradlew.bat runClientGameTest -Pjei=only    # only the test of the JEI plugin
.\gradlew.bat runClientGameTest -Prei         # the same with REI, plus the test of the REI plugin
.\gradlew.bat runClientGameTest -Prei=only    # only the test of the REI plugin
```

Add `-Pjei` or `-Prei` to `runClient` to try the plugin in the development client. The two options can be combined.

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
