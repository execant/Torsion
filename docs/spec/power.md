# Rotational power

## Quantities

Power travels as a pair of integers: torque τ in N·m and angular speed ω in
rad/s. Power is P = τ·ω in watts, held in a 64-bit integer. Nothing is stored
and nothing is drained: a machine either receives a pair that meets its
minimums or it does not run.

## Propagation

Every block that carries power has one or more input faces and output faces.
Each server tick it reads the pair offered on its input face by the
neighbouring block and recomputes what it offers on its output faces. A block
offers power only on its output faces; a neighbour that touches any other
face reads nothing. Power therefore moves one block per tick along a line, and
a broken line drops to zero on the next tick.

Blocks are oriented so that power flows toward the player who placed them:
the output face points at the player, the input face away. Looking more than
60° up or down places vertical blocks the same way.

## Enchanted machines

Some machines take enchantments, each only those it has a use for. An
enchanted book used on one raises each enchantment it takes to the
book's level where the book's is higher, and is spent on it, save in
creative; the action bar names the machine and all it now holds. A
book that raises nothing is kept. A machine broken drops itself
enchanted with what it held, and placed again holds it once more.

## Animation

Rotating parts advance by (log2(ω + 1))^1.05 degrees per tick on the client,
so visible speed grows logarithmically with ω.

## Shafts

A shaft copies its input pair to its output. Materials: wood, stone, steel,
tungsten, diamond, bedrock. A shaft of radius 1/16 m fails when either limit
is exceeded:

- speed: ρ·(ω^k)²·r²/2 > σ, where σ is tensile strength and k a material
  exponent;
- torque: τ·r/J > s/16, with J = π·r⁴/2 and s the shear strength.

| material | ρ (kg/m³) | σ (Pa) | s (Pa) | k    | max τ | max ω     |
| -------- | --------- | ------ | ------ | ---- | ----- | --------- |
| wood     | 800       | 20e6   | 11.6e6 | 1.00 | 278   | 3577      |
| stone    | 3000      | 100e6  | 40e6   | 0.89 | 958   | 11561     |
| steel    | 7800      | 400e6  | 280e6  | 0.78 | 6711  | 57005     |
| tungsten | 10100     | 980e6  | 400e6  | 0.70 | 9587  | 314244    |
| diamond  | 3500      | 5e9    | 2.9e9  | 0.67 | 69508 | 4121484   |
| bedrock  | -         | -      | -      | -    | none  | none      |

Tungsten's density is the 80/20 iron/tungsten blend (0.8·7800 + 0.2·19300).

Overspeed makes a small explosion and may throw a fragment (sawdust, gravel,
scrap, diamond, bedrock dust by material, 1 in 24). Overtorque snaps the shaft
with a breaking sound and may drop a stick, cobblestone, steel rod (steel and
tungsten), diamond or bedrock dust (1 in 24). A failed shaft stays in place,
carries nothing and is mended by using its material's rod on it (a stick for
wood); the cross shaft takes a steel rod.

A cross shaft carries two independent straight paths at right angles through
one block, horizontally only.

## Gearboxes

Ratios 2, 4, 8, 16, in the same six materials. In torque mode (default) the
output is ω/n and τ·n; in speed mode ω·n and τ/n. Results are capped at
(2³¹ − 2)/2 for both τ and ω. Integer division truncates; zero output torque
forces ω to zero. The sneak-screwdriver toggles the mode.

A gearbox fails like a shaft of its material, testing speed against the
larger of its input and output ω and torque against the larger of its input
and output τ. A failed gearbox explodes, drops n fragments of its material and
is removed.

Wear, lubricant, temperature and bearings are in materials.md, "Gearbox
wear".

## Bevel gears

A 1:1 right-angle transfer between any two non-opposite, non-equal faces
(24 configurations). Speed and torque pass unchanged.

Placed, it takes power on the face it was set against and gives it out
toward the player where it can. Used with an empty hand it opens a
screen with a column of input sides and one of output sides; picking an
input keeps the output where it still turns from it and else moves it to
north, or up for a horizontal input; outputs in line with the input
cannot be picked. The screwdriver steps through the outputs, and
sneaking with it through the inputs.

## Clutch

Passes power while its redstone condition holds: by default the clutch is
engaged when powered; the sneak-screwdriver inverts it. Horizontal or vertical.

## Engines

Engines face horizontally and output on one face. While running, ω rises each
tick by 4·log2(ω_max + 1) until it reaches ω_max; torque is the engine's rated
torque. When the engine stops, ω falls each tick by ω/256 + 1 and torque stays
until ω reaches zero.

| engine            | ω (rad/s) | τ (N·m) | P        |
| ----------------- | --------- | ------- | -------- |
| DC electric       | 256       | 4       | 1.024 kW |
| wind              | 1024      | 8       | 8.192 kW |
| steam             | 512       | 32      | 16.38 kW |
| gasoline          | 512       | 128     | 65.54 kW |
| AC electric       | 256       | 512     | 131.1 kW |
| performance       | 1024      | 256     | 262.1 kW |
| hydrokinetic      | 32        | 16384   | 524.3 kW |
| microturbine      | 131072    | 16      | 2.097 MW |
| gas turbine       | 65536     | 1024    | 67.11 MW |

DC electric: runs while it receives a redstone signal, or always once a
redstone upgrade is fitted.

A redstone upgrade used on a DC or AC engine, a magnetizer or an
engineering bench fits it a clock and is used up; the clock drops as an
upgrade again when the machine is broken. A DC engine with one runs
whether powered or not. On an AC engine or a magnetizer the clock counts
as an alternating signal for as long as no signal comes in, clicking
every 6 ticks; a steady signal stops it, and an alternating one still
works. The upgrade is crafted from redstone in the corners, a clock over
steel between nether quartz, and an ender pearl at the bottom.

Engines that keep fuel, water or heat open a screen with their slots and
gauges when used with an empty hand, and give a comparator signal for the
tank that matters most. An engine that breathes air stops when a fluid
touches it on a side and no side is open to air or a replaceable block.
Engines burn one unit of fuel every few ticks while they give power, four
times as often while they are still spinning up.

Every engine starts at the ambient temperature: 30 °C times the biome's
temperature, plus 40 °C in dimensions where water boils away. Once a
second it rises back to ambient if it fell below; an engine with no rules
of its own cools while off by (T − ambient)/256, at least 1 °C.

An integrated gearbox, 2:1, 4:1, 8:1 or 16:1, is taken into any engine
used with it while the engine stands still and has none, and is used up.
It must first hold 500 mB, filled at a filling station: with lubricant
the engine's torque is multiplied by the ratio and its top speed divided
by it; with liquid nitrogen the other way round. A broken engine drops
its gearbox again, empty. The housing is forged at 1200 °C from steel
around two bedrock shafts on the diagonal, with a glass pane in the
corner, and takes a bedrock gear unit of its ratio in the crafting grid.

While it gives power an engine replays its running sound, a vanilla
sound under an event of Torsion's own, each time the last one has played
out, and at once when it starts. Volume, pitch and ticks between plays:

| engine                | sound                | volume | pitch | ticks |
| --------------------- | -------------------- | ------ | ----- | ----- |
| DC and AC electric    | beacon hum           | 0.125  | 1     | 116   |
| gasoline, performance | minecart interior    | 0.33   | 0.9   | 128   |
| steam                 | rising bubble column | 0.7    | 1     | 66    |
| hydrokinetic          | flowing water        | 1      | 0.9   | 58    |
| wind                  | elytra wind          | 1.1    | 1     | 205   |
| microturbine          | minecart rolling     | 0.125  | 2     | 20    |
| gas turbine           | blaze breath         | 1      | 1     | 50    |

A control unit plays it at 0.4, 0.6, 0.8 or 1 times the pitch on
standby, low, medium or full, and a damaged gas turbine at 1/(0.125·d +
1) for damage d; the ticks between plays are divided by the same factor.
Wool above and below the engine, or above and on both sides off its
shaft, muffles it to 0.3125 of the volume; a control unit below counts
as wool. Of a line of hydrokinetic engines only the front one sounds.

An engine struck by an EMP (see the defence spec), save the hydrokinetic
and wind engines, stops dead at once and gives no power, burns nothing and
throws sparks one tick in sixteen until it is broken and set down again.

### Wind engine

A rotor sweeps the 3×3 square of blocks behind the engine (the face away
from its output). It runs only while every block there is air or
replaceable; a block in the sweep stops the rotor dead. It cannot be
placed with the sweep blocked or next to another wind engine. Living
things in the sweep take 1 damage each tick it turns. It burns no fuel.

Its top speed is 1024 rad/s × (1 − p), never below zero, where p comes
from the air behind it at the engine's height: row n (1 to 32 blocks
back) spans 1 + (n − 1)/3 blocks to each side of the line, and f(n) is
the fraction of that row that is neither air nor replaceable. With
w(n) = (1.2 − (n − 1)/32)¹², p = √(Σ w·f / √Σ w). One row is checked
again each tick, cycling through all 32; all are checked when the
engine first runs or after it is turned.

### Steam engine

Holds 60 000 mB of water, filled by water bucket in its slot or used on
it. Runs while at 100 °C or more with water in it. Every 18 ticks of
power it boils off water by temperature, four times as much over lava:

| temperature | water (mB) |
| ----------- | ---------- |
| < 110 °C    | 10         |
| ≥ 110 °C    | 25         |
| ≥ 120 °C    | 50         |
| ≥ 125 °C    | 60         |
| ≥ 130 °C    | 75         |

Once a second: fire below adds 1 °C (2 °C where water boils away), lava
below 2 °C; fire below in a biome under 0 °C counts the ambient as 30 °C
warmer. Below ambient it warms by (ambient − T)/40, at least 1 °C; with
no fire or lava below and above ambient it loses 1 °C; above ambient it
then loses (T − ambient)/96. Past 150 °C it fails: dry, it melts into
lava; with water, it bursts with a blast of power 2 and drops up to 17
scrap. Water poured into a boiler that has been dry and boiling for more
than 900 ticks flashes to steam with a blast of power 6. The comparator
reads the water level.

### AC electric engine

Holds one magnetized shaft core (see the magnetizer in processing.md)
and runs while the core has any charge and its redstone signal
alternates: the last three ticks saw it both on and off. Every 600 ticks
of power the core loses a microtesla; a tungsten core only half the
time. Its screen shows the core's charge.

A magnetized core carried within 6 blocks along each axis of an AC
engine that is not running stirs it every tick: it puts out torque
0.0625 log2 B / d of its rated torque and a quarter of that share of its
rated speed, B the core's charge in microteslas and d the distance from
the carrier's block corner to the engine's centre, then coasts down as
usual.

### Hydrokinetic engine

A paddle wheel turns in the 3×3 square across the output axis, centred on
the engine; every block of it but the engine must be air, fluid or
replaceable, or the wheel stops dead, and the engine cannot be placed
otherwise. The fluid column stands in that square, on the side to the
right of the output (looking along it). The engine runs while it has
lubricant and the column is at least two blocks of the same fluid
counting up from the engine's height (h, up to 256); gases and fluids of
no density do not turn it.

With v = 0.92 √(2·9.81·h^1.5/32) / max(0.25, (viscosity/1000)^0.375),
its speed is ⌊2v⌋ rad/s, 1 to 32, and its torque ⌊0.0625 · min(12000,
density) · v²⌋ N·m, at most 16 384. Each hydrokinetic engine lined up
behind it, facing the same way, running at the same speed and not torn,
adds its rating once more. Torque past four times 16 384 (sixteen with
a bedrock shaft) tears the wheel: from then on it gives 1 N·m and smashes
any solid block in its square each tick it turns. A bedrock shaft used
on it mends the wheel for good, and the engine keeps it when broken.

It holds 24 000 mB of lubricant, poured in or drawn out by the bucket,
and uses 1 mB every 10 ticks while it turns (none when torn); engines in
line along the output axis even out their lubricant, a quarter of the
difference each tick, and a reservoir in line takes all of it that fits.
A fluid of 900 K or more bursts it one tick in 50, with a blast of power
2, or 3 with fire while it holds lubricant. Anything alive in its square
takes 1 damage each tick it turns. Used with an empty hand it reports
its lubricant, the height of the fall and whether the wheel is torn.

### Gasoline engine

Burns ethanol from a 240 000 mB tank: 10 mB every 12 ticks of power. An
ethanol crystal in its slot melts into 1000 mB as soon as there is room;
an ethanol bucket used on it pours in 1000 mB, and an empty bucket draws
1000 mB back out. Runs while it has fuel and is not drowned. The
comparator reads the fuel level.

### Performance engine

A gasoline engine (same tank, buckets and crystals, 10 mB every 6 ticks)
with a second slot for additives: redstone gives 1, gunpowder 2, blaze
powder 4, taken while it holds fewer than 240. With additives it runs at
its own rating; without, at the gasoline engine's. Each burn has a 1 in
30 chance to use one additive.

It holds 60 000 mB of water, poured in by the bucket. Once a second while
it gives power it heats by 1 °C, then, with water and above ambient,
boils off 20 mB to cool by 1 °C. Off and above ambient it cools by
(T − ambient)/100 when more than 300 °C over, /50 over 100, /10 over 40,
/2 over 4, and to ambient otherwise. Past half its 240 °C limit it
smokes now and then, past four fifths all the time; past 240 °C it
explodes with a blast of power 6 that sets fires and drops up to 27
scrap.

A performance upgrade used on a gasoline engine makes it a performance
engine facing the same way, keeping its fuel, crystals and heat; it is
used up. It is crafted from silumin ingots around a radiator, over gold
ingots around a 2:1 steel gear unit, over a base panel.

### Microturbine

Burns jet fuel from a 240 000 mB tank: 10 mB every 48 ticks of power, so
a full tank lasts 16 hours at speed; it takes about 96 s to reach
131 072 rad/s. A jet fuel bucket used on it pours in 1000 mB and an
empty bucket draws 1000 mB back out. Runs while it has fuel and is not
drowned. The comparator reads the fuel level.

### Gas turbine

Burns jet fuel like the microturbine, 10 mB every 2 ticks, and runs
while it has fuel, is not drowned and has taken less than 8 points of
blade damage. Its torque halves with each point of damage. It draws air
in at the back and blows its exhaust out of the output face.

The block at the intake sets the top speed: none for a full block, all
of it for air or anything without collision and for iron bars, three
quarters for a fence, half for a glass pane, a quarter for a wall, and
otherwise one less the share of the block its box fills (a box hugging
one edge counts as none along that axis; one reaching the top three
quarters counts 0.125 taller).

While it turns, it pulls in what it can see through slabs behind the
intake, one to eight blocks back, each 1, 3, 5 … blocks across and high:
everything but players in creative or spectator mode, turret shots and
the ender dragon gains (centre − position)/20 of speed each tick, a
player in bedrock boots or bedrock spring boots a tenth of that. What
comes within 1.2 blocks of the intake is swallowed. Items and experience
are thrown out of the exhaust, one block out (two when that block is
solid), at 1.5 blocks a tick: armour loses up to 200 durability and
tools up to 40, breaking if that uses them up; stone comes out as
cobblestone for 4 points of damage, cobblestone as gravel for 2, gravel
as sand for 1; a screwdriver sets the damage to 2 and starts a failure.
Living things are set alight for 2 s and killed; each that is not a
chicken, bat, silverfish or parrot adds a point of damage, with a 1 in 5
chance to start a failure and heat it to at least 800 °C.

Jet fuel at the intake starts a failure at 900 °C one tick in 200. A
fluid of 500 K or more may add damage once a second: one tick in
1 + (2000 − T)/500 below 2000 K, then one in 1 + 2 × damage.

Every 10 ticks while running it moves toward an exhaust temperature of
1200 °C × ω/65 536, rising by a sixteenth of the gap and falling by a
thirty-second, at least 1 °C; it keeps its heat while off. Each tick
it turns, a steam engine one to three blocks into the exhaust is set to
its temperature, and anything alive within four blocks takes 1 fire
damage.

A damaged turbine starts to fail one tick in 1800 × (9 − damage). A
failure bangs, hurts everything within 3 blocks of the 8 in front by 8
and anything else within 4 by 4, and from then on, each tick it turns:
sets alight anything within 6 blocks of the exhaust, heats the 16
blocks in front to 800 °C, may backfire (a harmless blast of up to
power 2: one tick in 10 under a twelfth of a tank, then one in 20
under a quarter or else one in 40), and heats by 1 °C every other tick.
Past 1000 °C it bursts: the blocks within 6 heat to 1000 °C, and a
blast of power 12 with six of power 4 to 6 around it, all with fire.

A turbine component used on a damaged turbine repairs it fully, ends a
failure and halves its heat (not below ambient); a compressor takes off
1 point. A broken turbine keeps its damage. The screen shows fuel,
temperature (out of 1500 °C) and damage.

An afterburner upgrade used on a gas turbine fits it an afterburner,
which a switch on its screen turns on and off and which a broken turbine
keeps. While it burns the turbine gives twice the torque (before its
damage halves it), burns 25 mB rather than 10, and is out of reach of a
control unit. Its exhaust aims for 1750 °C and does not cool; it heats
the five blocks before it, setting steam engines to its temperature and
the blocks themselves to it, up to 1400 °C, and hurts what is alive
within four by 4. It throws flame from the exhaust and roars every 50
ticks, and every 200 ticks heats by 1 °C more, hissing and smoking from
600 °C; past 2000 °C it starts to fail. The screen's temperature then
reads out of 2000 °C. The upgrade is crafted from two high-temperature
combustors down the left, igniters down the right and bedrock dust
around a compound turbine.

Heat reaching blocks: ice turns to water and snow melts above 0 °C,
water boils away at 100 °C, and flammable blocks catch fire at 300 °C.

## Tools

- Screwdriver: use cycles a block's orientation; sneak-use toggles its
  mode (gearbox torque/speed, clutch polarity). It and the power gauge
  show the machine they are used on as the IO goggles would, fading over
  about three seconds.
- Power gauge: use on a power block, pipe, tank or other machine to read
  it: what the block takes in, gives out or carries, as τ, ω and P, or
  that it has no power; each of the least torque, speed and power a
  machine works on that it is not given; its temperature, if it has one;
  how far it reaches, and at most, for a machine that works at a
  distance; how long one operation takes, in seconds, for a machine that
  works in operations; what each of its tanks or its pipe holds; and
  lines of its own. Engines give how long their fuel lasts at speed,
  that they are under water when they need air, and their integrated
  gearbox; the magnetostatic engine its draw in FE a tick and the dynamo
  what it makes, and whether power is past its limits; a gearbox its
  wear, lubricant and temperature; a worm gearbox the share of speed it
  loses; bevel gears their output side; a borer that it is jammed; a
  fractionator its yield; a pump drawing water its multiple; a heat ray
  how long it sets things alight; a player detector its reaction time; a
  splitter its branch; a distribution clutch each side it drives, with
  the torque that side asked for or as the rest in line; a pulley that
  it splits its power or slips; a spring-run machine how long its coil
  lasts; a solar tower its plant's mirrors, what its towers count and
  its light, or that it has no plant; a ground-penetrating radar how
  much of the ground under it is open; a spring accumulator the energy
  it holds, of its most; a hydrokinetic engine how far its water falls;
  a gas turbine that its intake is partly blocked, and the harm what it
  swallowed has done.
- Handbook: use to open a book of chapters, each a grid of its pages; a
  page explains a block, a family of items or an idea in a few lines,
  over a grid of the items it covers when there are several. The back
  link climbs from page to chapter to contents, and the book opens where
  it was left. Crafted from redstone, an iron ingot and six paper.

## Engine control unit

Placed under a gasoline or performance engine, a microturbine or a gas
turbine, it sets how hard the engine runs:

| setting   | top speed | fuel lasts                    |
| --------- | --------- | ----------------------------- |
| shut down | 0         | not burnt                     |
| standby   | 1/16      | 64 times as long (turbines 8) |
| low       | 1/4       | 8 times (turbines 1)          |
| medium    | 1/2       | 2 times (turbines 1)          |
| full      | 1         | 1 time                        |

Shut down, the engine stops dead. Otherwise its top speed is divided as
the table says and it spins up or down toward it, burning fuel four
times as fast while it is below that speed, as an engine always does
while it spins up.

With redstone control on, a full signal shuts the engine down and
weaker ones choose full speed for 0 to 2, medium for 3 to 5, low for 6
to 8, standby for 9 to 11 and shut down for 12 to 14. Once the signal
changes the unit holds the new reading for 60 ticks.

It holds 3000 mB of the engine's fuel, ethanol or jet fuel, which fuel
lines bring in on any side, and every tick passes a quarter of it, plus
1 mB, up to the engine.

Made on the engineering bench: steel ingots down both sides, a circuit
board, a gold ingot and redstone down the middle.

## Solar plant

Solar towers and solar mirrors touching one another, face to face, make
up a plant, up to 4096 blocks. Each column of tower blocks is a tower;
its effective height counts the blocks from the highest level that has
a mirror beside it upward, at most 32. Sorted from the tallest, the
towers add up their heights, each counting 0.72 times the one before,
and the sum rounds down to one of 0 to 6, 8, 10, 12, 16, 20, 24 or 32:
the tower multiplier. The tallest tower is the primary one.

A mirror works while it is whole and open to the sky above. The plant's
brightness is the share of mirrors working times the light over 15:
with the sky darkened d of 11 by night or weather, the sun gives
15 × (0.8 (1 − d / 11) + 0.2), rounded down, and when that is no more
than 0.21 of full the moon gives 3 at full moon, 2.4, 1.5, 0.6 and 0.15
at new moon. Plants look over their towers, mirrors and light every
five seconds.

The bottom block of the primary tower drives a shaft below it at
512 rad/s with brightness × multiplier × (mirrors + 1) N·m, at most
16 384, while it has the water: every tick it boils
10 + 16 log2 P mB, P in watts, rounded up to tens, or to hundreds from
100 and thousands from 1000. It holds 4000 mB, piped into any block of
its tower.

Above the top of each tower, five degrees per mirror at full brightness
heat the 7 by 7 blocks there, up to 1750 °C, as the gas turbine's
exhaust does; above 400 °C it sets living things there alight for three
seconds, and at 1500 °C the tower top melts into lava.

Each mirror's pane turns, half a degree a tick, to face halfway between
the sun, or the moon while the sun is down, and the top of the tower
nearest it, which the primary tower tells it every time it looks over
the plant. A broken pane shows cracks and stays where it was. The aim
only shows: it does not change the power.

Anything as big as a person landing on a mirror from half a block or
more breaks it and takes a point of damage; a mirror used on a broken
one mends it.

Made on the engineering bench. Tower: base panels in the corners, pipes
down the middle and black dye either side. Mirror: glass either side of
a mirror, a steel gear below it, base panels either side of a circuit
board.

## Forge Energy

One FE a tick stands for 100 W of shaft power, both ways.

### Magnetostatic engine

It takes Forge Energy in at its back and gives shaft power out of its
front. It comes in tiers 0 to 5: at tier n its torque is 8·4^n N·m, and
its screen sets its top speed to 2^k rad/s for any k up to 8 + n, or
stops it, as it is when set down. Every tick it turns it draws its
torque times its top speed, in watts, over 100 and over its efficiency,
0.9 − 0.08·n, rounded up; half as much again while it is still spinning
up. It spins up and down as the engines do, and spins up only while it
holds more than that draw.

It holds 1 + 200·c FE, where c is the least it takes in at once: 1, 3,
24, 187, 1491 and 11925 FE by tier. Smaller transfers are refused, and
it gives nothing back. Its screen also sets whether it ignores redstone,
runs only unpowered or runs only powered. It takes an integrated gearbox
as the engines do, while stopped, and its speed settings then skip those
the gearbox brings to nothing.

Once a second while it gives power its temperature rises by k·√P +
log2(n + 1), P in watts, k being 0.00275 with at least 50 mB of liquid
nitrogen in it and 0.14 with less. It then falls by a sixteenth of what
it stands above its surroundings, and a degree more within 16 °C of
them; with any nitrogen in it the surroundings count as 25 °C, and while
it is above them it uses T/10 mB a second, at least 2. Past 500 °C it
blows up, setting fires, with a blast of 3. It holds 24000 mB of
nitrogen, piped in on any side, and keeps its tier, energy and nitrogen
when broken.

Its tiers go up one at a time, each with its upgrade used on it; the
second tier's upgrade must first be magnetized to 720 µT (see the
magnetizer in processing.md). The efficiency upgrade, fitted once, makes
its efficiency 1 − 0.04·n^1.4. Tier upgrades 1 to 3 are crafted: gold,
redstone, ethanol crystals, steel and an impeller for the first; steel,
red gold, a tungsten shaft core and a gold coil for the second; steel,
red gold, tungsten and a circuit board for the third. Tier 4 is forged
at 1000 °C from cooling fins, tungsten, bedrock alloy and steel, tier 5
at 1800 °C from steel, spring tungsten and a bedrock gear, and the
efficiency upgrade at 1980 °C from red gold, an alternator, bedrock
alloy, tungsten, paddle plates and a power module.

Every 85 ticks that it gives power it hums, more quietly when muffled in
wool as an engine is. An EMP strikes it as it strikes the engines.

Made on the engineering bench: iron ingots either side of a gold coil,
silver ingots either side of a copper ingot, and base panels either side
of a diamond shaft core.

### Dynamo

Set against a face, it gives Forge Energy out of that face and takes
shaft power at the face opposite. Each tick it makes min(τ, 1024)·min(ω,
8192)/100 FE and pushes it into whatever takes energy on its output
face; what that does not take is lost, as it holds none. The flux
upgrade, used on it once, raises its torque limit to 2048 N·m, and stays
on it when broken.

A power gauge reads the shaft power it takes in, the energy it makes,
and whether it is past its limits.

Made on the engineering bench: a power module over two steel gears with
a steel ingot between, over steel ingots either side of redstone. The
flux upgrade is crafted from base panels at its corners, red gold
between them top and bottom, tungsten either side and bedrock alloy in
the middle.
