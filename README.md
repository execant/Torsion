![Torsion](src/main/resources/torsion_banner.png)

# Torsion

Torsion is a Minecraft mod about mechanical power. Engines turn shafts,
and shafts, gearboxes, belts and clutches carry that rotation to more
than a hundred machines that grind and refine ore, pump fluids, farm,
mine, light up the world and defend it. Power is torque times speed: a
gearbox trades one for the other, and every machine needs enough of the
right kind before it will run. Push a shaft past what its material can
take and it breaks.

Torsion is a remake of RotaryCraft, Reika's mod for Minecraft 1.7.10,
written from scratch for Minecraft 26.2 on NeoForge. RotaryCraft's
license does not allow any of its code or assets to be reused, so none
are: Torsion's code, textures, models, screens and handbook were all
made for it, and its sounds come from vanilla Minecraft. What carries
over is the gameplay: the machines, what they do and the numbers that
balance them. Names that RotaryCraft coined have Torsion names instead.

## Installation

Torsion needs Minecraft 26.2 with NeoForge 26.2.0.95 or newer. Put the
jar in the `mods` folder of your game, and of the server too when you
play on one.

## First steps

Craft the Engineering Handbook from an iron ingot between two redstone
over six paper. Its sixteen chapters explain every block and item, from
the basics of torque and speed to the late-game turrets.

A DC electric engine is the simplest place to start: it runs while it
gets a redstone signal and gives about 1 kW, enough for the first
machines. Engines and shafts send their power toward the player who
places them, so place them standing on the side of the machine they
should drive. The power gauge reads what any block carries, and the
screwdriver turns blocks and switches a gearbox between torque and
speed. Steel for better parts comes from the foundry; from
there the handbook leads on to wind, steam and gasoline engines, and
eventually to gas turbines that make tens of megawatts.

## Documentation

The handbook covers everything a player needs. For the exact rules,
formulas and numbers behind each machine, see the pages in `docs/spec/`.

## Building

You need JDK 25.

    ./gradlew build

The jar is written to `build/libs/`. `./gradlew runClient` starts a
development game with the mod loaded, and `./gradlew runGameTestServer`
runs the in-world test suite and exits when it finishes.

## Roadmap

These are planned, in no particular order:

- Integration with other mods: recipe pages in JEI, the extractor's
  ore line taking other mods' ores, a purifier that turns other mods'
  steel into Torsion's and a distiller for their fuels, a power bus
  driven by bundled redstone cables, and parts that tie into other
  mods' machines, such as casts for a smeltery.
- A multiloader build, so the same Torsion runs on Fabric and other
  loaders as well as NeoForge.
- Create integration: blocks that turn Torsion's torque and speed into
  Create's rotation and stress units, and Create's back into Torsion
  power.
- A server configuration file to switch off machines that break blocks
  or cause explosions, and to tune engine output and machine costs.
- More translations; Torsion ships in English and Brazilian Portuguese.
- Updates for new Minecraft releases.

See [CHANGELOG.md](CHANGELOG.md) for what each version adds.

## License

Copyright (c) 2026 execant. All rights reserved; see
[LICENSE.txt](LICENSE.txt) for what you may do with Torsion, such as
playing it on a server or putting it in a modpack.
