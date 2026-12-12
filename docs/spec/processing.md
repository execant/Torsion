# Processing machines

Machines that take shaft power to work on items. Each takes power on one
face, its shaft face, and does nothing below its minimum speed and power.

## Operation time

A machine's operation takes max(1, a − b·log2 ω) ticks, with a and b its
own. From 2^(1 + ⌊a/b⌋) rad/s on it runs 1 + ⌊log2 ω − ⌊a/b⌋⌋ operations
every tick instead, each finishing at once.

## Magnetizer

Takes power on its shaft face, the face away from the player who placed
it, and needs at least 2048 rad/s and 16 384 W. It holds one shaft core,
steel or tungsten, and works only while its redstone signal alternates:
the last three ticks saw it both on and off, which any clock of four
ticks or less keeps true, or a redstone upgrade's clock (see power.md).

Every max(2, 400 − 20·log2 ω) ticks of work it charges the core by one
microtesla, up to ω/2 µT: a steel core one time in two, a tungsten core
every time. The charge stays on the core as its magnetization. It also
takes a stack of the magnetostatic engine's second tier upgrade, which
it charges all at once, one time in four, up to ω µT, and only from
32768 rad/s. Its comparator output is 15 with nothing to charge in it
and 0 otherwise.

## Grinder

Takes power on its shaft face, the face away from the player who placed
it, and needs at least 128 N·m and 4096 W. Operations follow a = 840,
b = 60: 240 ticks at 1024 rad/s, one tick from 16 384 rad/s, two
operations a tick from 32 768 rad/s.

It holds one stack to grind and one of results. Each operation grinds one
item of the input into its grinding recipe's result while the result
stack has room; without a recipe or room it waits and its progress goes
back to zero. Its comparator output is 0 while it can grind and 15
otherwise. Hoppers put into the input only what it can grind and take
from the result slot.

While it has the torque and power to run, a living thing standing on it
takes 3 damage each tick.

Oil seeds also press into lubricant: each one adds 64 to 160 mB times
its share (data map `torsion:seed_oil`, 1 for canola seeds), and it
grinds a seed only with 112 mB of room left in its 4000 mB lubricant
tank. Each level of Fortune on it adds a tenth to a fifth of that, a new
share drawn each seed. A seed without a grinding recipe still presses.
Hoses take the lubricant at its sides, and an empty bucket alone in its
bucket slot is filled once it holds 1000 mB; hoppers put buckets in and
take full ones out.

The recipes are data (type `torsion:grinding`, one ingredient, one result
stack):

| in                                        | out                 |
| ----------------------------------------- | ------------------- |
| stone, stone bricks                       | cobblestone         |
| cobblestone                               | gravel              |
| gravel, glass, sandstone                  | sand                |
| sandstone stairs                          | 6 sand              |
| cobblestone stairs                        | 2 gravel            |
| stone brick stairs, stone pressure plate  | 2 cobblestone       |
| furnace                                   | 8 cobblestone       |
| glowstone                                 | 4 glowstone dust    |
| bricks, clay                              | 4 clay balls        |
| brick stairs                              | 6 clay balls        |
| brick                                     | clay ball           |
| netherrack                                | netherrack dust     |
| soul sand                                 | tar                 |
| coal                                      | coal dust           |
| canola seeds                              | canola husks        |
| wheat                                     | 3 flour             |
| bedrock alloy ingot                       | 4 bedrock dust      |
| aluminum ingot                            | aluminum powder     |
| sugar cane                                | 3 sugar             |
| bone                                      | 9 bone meal         |
| blaze rod                                 | 6 blaze powder      |
| ice                                       | 4 snowballs         |
| log                                       | 16 sawdust          |
| planks, wooden fence, ladder              | 4 sawdust           |
| wooden stairs                             | 6 sawdust           |
| wooden pressure plate                     | 8 sawdust           |
| bowl                                      | 12 sawdust          |
| crafting table, fence gate                | 16 sawdust          |
| wooden door, sign, wooden trapdoor        | 24 sawdust          |
| chest, note block, jukebox                | 32 sawdust          |
| stick                                     | 2 sawdust           |
| a flower                                  | 6 of its dye        |
| an ore the extractor takes                | 3 of its flakes     |

Made on the engineering bench: steel ingots in the top corners, saw
blades either side of a steel gear, three base panels below.

## Fractionator

Refines ethanol into jet fuel. Takes power from below and needs at least
8192 rad/s and 65 536 W. Operations follow a = 800, b = 40: 280 ticks at
8192 rad/s.

It holds 16 000 mB of ethanol, poured in by the bucket or piped in at
any side, and 240 000 mB of jet fuel, drawn out by the bucket or by a
fuel line on top. Six slots take one ingredient each, every one a
different ingredient, with these weights: blaze powder 1.5, coal dust 1,
magma cream 0.75, pink dye 0.5, netherrack dust 2, tar 1.5. A seventh
slot takes a ghast tear, the solvent, which is never used up. Hoppers
put ingredients and the ghast tear in by the same rules and take nothing
out.

A batch needs all six ingredients, the ghast tear, 250 mB of ethanol and
room for 2200 mB more fuel. It uses up one ingredient picked by weight
and, one time in two, a second one picked by weight among the other
five, takes the ethanol and makes yield · r mB of jet fuel, with r drawn
from 1000 to 2200.

Every 20 ticks the pressure p, in kPa, moves toward a level set by the
average torque τ over those ticks. From the ambient 101 kPa it loses
sign(d) · max(1, |d| / 16), where d is the excess, eight times that when
τ is 0, and gains 1.8 · √τ; the result t is capped at 1000. When t is
above p the pressure climbs by max(1, min(r, (t − p) / 4)), with r drawn
from −7 to 19, otherwise it drops straight to t. Torque near 460 N·m
holds it around 720 kPa and torque near 1000 N·m at the top.

The yield follows straight lines between these points:

| p (kPa) | 0    | 100  | 180 | 500 | 720 | 850 | 1000 |
| ------- | ---- | ---- | --- | --- | --- | --- | ---- |
| yield   | 0.01 | 0.05 | 0.1 | 0.4 | 1   | 1.5 | 2.5  |

Its comparator output is 15 · yield / 2.5, rounded down.

Made on the engineering bench: gold ingots down both sides, a fuel line
on top, a mixer in the middle and a base panel below.

## Fermenter

Takes power on its shaft face, the face away from the player who placed
it, and needs at least 32 rad/s and 1024 W. It holds 4000 mB of water,
poured in by the bucket or piped in at any side, and works only while it
holds some.

It has a culture slot, a feed slot and an output slot. Sugar over dirt
grows yeast: one yeast for one sugar, and one time in four a dirt as
well. Yeast over a plant ferments it into sludge: the plant's sludge
value for one plant, and one time in two a yeast as well. Every batch
uses 50 mB of water. The sludge values are a data map
(`torsion:sludge`, items or item tags to a whole number):

| plant                                                     | sludge |
| --------------------------------------------------------- | ------ |
| sapling, lily pad, poppy, dandelion, sugar cane, potato   | 1      |
| sawdust                                                   | 1      |
| leaves, short grass, vine                                 | 2      |

Operations follow a = 480, b = 35, divided by a rate set by its
temperature T in °C. Below 20 °C the rate is 1 / (20 − T), above 40 °C
1 / (T − 40), and between them (1 − |T − best| / 16)^0.2, where the best
temperature is 25 °C for yeast and 35 °C for sludge. Past the overrun
speed it does rate times as many operations a tick, at least one.

Every second its temperature moves toward that of its surroundings: the
biome's, 5 °C less beside a water source, 15 °C less beside ice, 50 °C
more beside fire and 200 °C more beside a lava source. It moves by a
degree, or two when more than twice as far off, and never passes 60 °C.
At 60 °C, while it runs, a yeast in it dies every 2 to 19 ticks.

Its comparator output is 0 while it can work and 15 otherwise. Hoppers
put sugar and dirt into it, or yeast and plants while it has a redstone
signal, and take from the output.

Made on the engineering bench: steel ingots in the corners, base panels
on the edges and an impeller in the middle.

## Cooling fin

A plate of fins fixed to the face of the block it was placed against.
Every 20 ticks, or 40 or 80 as the screwdriver sets it, its own
temperature moves toward its surroundings, up by a degree or down by
two: the biome's temperature, 5 °C less beside water, 15 °C less beside
ice, 2600 °C beside lava. Then, if the machine it is fixed to is hotter
than the fin, the machine loses a degree and the fin gains one.

It cools the steam and performance engines, the gas turbine, the
foundry and the fermenter. A living thing standing on a fin at 200 °C
or more takes a point of damage for every 200 °C, each tick.

Made on the engineering bench, three at a time: two rows of steel rods
over three base panels.

## Extractor

Breaks ore down in four stages, each with its own input slot, output
slot, needs and operation time, all driven from below:

| stage    | makes    | from     | needs                       | a, b     |
| -------- | -------- | -------- | --------------------------- | -------- |
| drill    | dust     | ore      | 512 N·m, 65 536 W           | 900, 60  |
| slurry   | slurry   | dust     | 2048 rad/s, 16 384 W, water | 400, 20  |
| solution | solution | slurry   | 8192 rad/s, 32 768 W, water | 600, 30  |
| flakes   | flakes   | solution | 256 N·m, 65 536 W           | 1200, 80 |

Each operation turns one item into one of the next, or two by the ore's
doubling chance: one in two, nine in ten for emerald. The slurry and
solution stages use 125 mB of water each, from 16 000 mB piped in at
any side. What a stage makes moves on to the next stage's slot, as many
items a tick as that stage works through. A stage waits while its
output holds 63 or more, or while the bonus slot is full.

It takes the ores in the common ore tags of coal, iron, gold, redstone,
lapis, diamond, emerald, nether quartz and copper. Flakes smelt into
one of the ore's product, four redstone or six lapis. The flakes stage
sometimes adds bonus flakes: tungsten to iron one time in 40, silver to
gold one in 8, aluminum to redstone one in 4 and to lapis one in 8, and
gold to copper one in 4; silver and aluminum flakes smelt into their
ingot, tungsten flakes only in a furnace a friction heater keeps at
1350 °C.

A bedrock drill bit used on it is fitted for good: from then on the
drill stage always makes two dust of each ore. Broken, the extractor
drops the bit.

Hoppers put ore into the drill stage and take the flakes and the bonus
flakes.

Made on the engineering bench: steel, planks and steel across the top,
stone, an impeller and a drill bit across the middle, a base panel, a
steel rod and netherrack below.

## Pulse jet furnace

Driven from below; it fires only at 131 072 rad/s or more. It holds
8000 mB of jet fuel and 3000 mB of water, both piped in at the sides,
fuel lines for the fuel.

Every 20 ticks, while it turns fast enough and has fuel, its
temperature T rises by max((1000 − T) / 8, 4). Then it cools: with
water in it, one time in three it boils off 50 mB, or 100 or 200 where
the surroundings are at 90 or 180 °C, while T is 500 or more, and T
drops by T / 64, or T / 256 in surroundings of 300 °C. Last it moves
toward its surroundings by d: 2, or 4, 6 or 8 in cold below 5, −5 and
−40 °C; 1 above 30 °C; none when they are as hot as it; and it gains a
degree instead in surroundings of 300 °C while firing. It heats the
blocks beside and above it as the gas turbine's exhaust does, and
past 1000 °C it bursts in an explosion of power 12 that sets fires and
scatters scrap.

An item smelts once the furnace is at its recipe's temperature: after
100 firing ticks, or 50, 25 or 12 at 900, 950 and 980 °C, and 20 more.
While it smelts it burns 100 mB of fuel every 100 ticks. Its recipes are
data (type `torsion:pulse_jet`: one ingredient, one result stack, a
temperature): obsidian into blast glass at 850 °C, an iron ingot into
two steel ingots at 900 °C, red gold dust into a red gold ingot at 400
°C, and iron, gold, diamond and steel tools, armour and goods back into
their metal at 769, 532, 850 and 685 °C.

Uncooled it settles near 984 °C; water holds it near 875 °C, hot
enough for blast glass but not for steel. Anything standing on it takes
a point of damage per 100 °C. Its comparator output is 0 while it can
smelt and 15 otherwise.

Made on the engineering bench: obsidian, a compressor and a diffuser;
a pipe, a combustor and obsidian; three base panels.

## Blast glass

Glass that takes 10 to break, needing an iron pickaxe, and stands up to
explosions as well as obsidian many times over (resistance 6000).

Six blast glass make 16 blast glass panes on the crafting table. A pane
joins panes, glass and solid faces beside it as a glass pane does, and
is as hard and as resistant as the glass; a bedrock pickaxe cuts it at
32 rather than 48.

## Centrifuge

Driven from below; it needs 4096 rad/s and 16 384 W. Operations follow
a = 1200, b = 60: 480 ticks at 4096 rad/s.

It holds one stack to spin, nine slots for what comes out and a
10 000 mB tank that pipes draw from at its sides and top. Each operation
works through up to the recipe's batch of the input, one at a time,
while every item the recipe could make still fits and its fluid has
room; each output and the fluid come out at their own chance. Hoppers
put in only what it spins and take from the nine output slots.

Fortune on it raises each item's chance short of certain, p, to
p^(1 / (1 + level / 3)): Fortune III gives a 25 % output 50 %. Each
level of Luck of the Sea wrings a tenth more of a recipe's fluid,
rounded down.

Its recipes are data (type `torsion:centrifuge`: an ingredient, outputs
with a chance in percent, an optional fluid with an amount and a
chance, and a batch size):

| in              | out                                                       |
| --------------- | --------------------------------------------------------- |
| magma cream     | slime ball, blaze powder                                  |
| melon slice     | 4 melon seeds                                             |
| pumpkin         | 12 pumpkin seeds                                          |
| wheat           | 4 wheat seeds                                             |
| gravel          | flint 50 %, sand 75 %                                     |
| netherrack dust | glowstone dust 25 %, gunpowder 80 %                       |
| dirt            | sand 80 %, clay 10 %, wheat seeds 2 %, and seldom pumpkin |
|                 | or melon seeds, an oak sapling or grass                   |
| blaze powder    | gunpowder                                                 |
| sludge, by twos | filtered sludge 80 % and 20 %, compost 25 %               |
| canola husks    | 90 mB of lubricant                                        |

Filtered sludge smelts into ethanol crystals.

Made on the engineering bench: steel ingots either side of a glass pane
and down both sides, base panels either side of a four-to-one steel
gear unit.

## Compactor

Takes power on its shaft face, the face away from the player who placed
it, and needs at least 4096 N·m and 262 144 W to press. It holds four of
one item and an output slot; each operation turns one of each of the
four into the recipe's result while the output has room.

Every second its pressure p, in kPa, leaks toward the ambient 101: by
max((p − 101) / 200, 1), or a six-hundredth where water boils away, and
climbs by max((101 − p) / 40, 1) below it; a turning shaft adds
128 log2 τ. It settles near 101 + 25 600 log2 τ, so pressing carbon
takes torque in the millions of N·m, or the nether.

Its temperature moves toward the biome's, down by max((T − T0) / 200, 1)
and up by max((T0 − T) / 40, 1); lava beside it adds 4 °C a second,
fire 2 and the nether 1, while water takes 1 above 600 °C and ice or
snow 2. It heats the block above it. Past 600 000 kPa or 1000 °C it
bursts.

Its recipes are data (type `torsion:compacting`: an ingredient, a
result stack, the pressure and temperature it needs and a stage of 1 to
4 that sets its speed: a = 300 s, b = 15 s):

| four of      | make          | kPa     | °C  | stage |
| ------------ | ------------- | ------- | --- | ----- |
| coal         | 2 anthracite  | 550 000 | 800 | 1     |
| charcoal     | 3 anthracite  | 550 000 | 800 | 1     |
| anthracite   | 2 prismane    | 550 000 | 800 | 2     |
| prismane     | 2 lonsdaleite | 550 000 | 800 | 3     |
| lonsdaleite  | 2 diamonds    | 550 000 | 800 | 4     |
| blaze powder | glowstone     | 2000    | 600 | 1     |
| ice          | 2 packed ice  | 24 000  | −80 | 1     |

Its comparator output is 0 while it can press and 15 otherwise.

Made on the engineering bench: steel ingots in the top corners, press
heads round a tungsten sixteen-to-one gear unit, base panels in the
bottom corners.

## Friction heater

Faces the block it heats; power comes in at its back. It works with at
least 32 N·m and 8192 W.

Every second, while it works and faces something it can heat, its
temperature T gains 3 log2 ω · log2 τ; then it loses a fifth of what it
has over its surroundings, 30 °C while it works and the biome's
otherwise, and a degree more within 4 °C of them. It never passes
2000 °C, where it may burst a furnace it heats, one second in 600.

A machine with a temperature that friction can reach, the foundry and
the compactor, has the gap up to the lower of T and its own limit closed
every tick by its share: all of it for the foundry, three quarters for
the compactor.

A vanilla furnace in front of it smelts with no fuel: its smelting
counts 1 + s a tick, s being 1 below 500 °C and 1 + √(2^((T − 500) /
100)) above, and finishes an item at 200. The heater's own recipes come
first while it is hot enough (data, type `torsion:friction`: an
ingredient, a result, a temperature and a duration in place of 200,
where s is scaled by min(1, (T / t)² − 1)): tungsten flakes into a
tungsten ingot at 1350 °C over 600, silicon dust into silicon at 800 °C
over 200. Above 300 °C it keeps the furnace lit for twice its excess, or
the furnace's own fire if longer, and the furnace's arrow shows its
count; each item gives the vanilla recipe's experience rounded up, or 1
for its own, dropped at the furnace.

Made on the engineering bench: steel ingots down the left, steel rods
across the middle, base panels across the bottom right.

## Obsidian maker

Driven from below; it needs 2048 rad/s and 32 768 W. It holds
320 000 mB each of lava and water, piped in at its sides, and nine
slots for what it makes. Operations follow a = 800, b = 60 while it
holds both.

Every second its temperature moves a degree toward its surroundings;
with lava in it, it climbs three more, up to 600 °C while it holds
water. With water and no lava it falls by two. Without water it heats
on, and at 1000 °C it melts into lava.

Each operation sets one block: obsidian for certain between 550 and
750 °C, by a chance falling to none at 500 and 900 °C, and cobblestone
otherwise. Obsidian takes 1000 mB of lava and 2500 of water,
cobblestone only 1000 of water. Cooling fins reach it, and hoppers take
from it.

Made on the engineering bench: steel ingots either side of a glass
pane, pipes either side of a mixer, three base panels.

## Rock melter

Driven from below by any power. Every second its temperature gains
log2 P, P in watts, and loses a sixty-fourth of its lead over its
surroundings, and a degree more within 64 °C of them: it settles near
64 log2 P above them. Above 50 °C it thaws ice and snow beside it, and
past 1800 °C it melts into lava.

It holds nine stacks to melt and 64 000 mB of what they melt into,
drawn off by pipe at its sides and top. While it is at least as hot as
the first meltable stack needs, it stores its input power every tick;
colder, the store fades by 15 % a tick. A stack melts once the store
holds twenty times its recipe's energy, and only into a tank that is
empty or holds the same fluid. Its recipes are data (type
`torsion:melting`: an ingredient, a fluid, an amount, a temperature and
an energy):

| melts            | into            | °C   | energy    |
| ---------------- | --------------- | ---- | --------- |
| stone            | 1000 mB lava    | 1000 | 5 200 000 |
| cobblestone      | 500 mB lava     | 1000 | 3 120 000 |
| netherrack       | 2000 mB lava    | 600  | 480 000   |
| stone bricks     | 1000 mB lava    | 1200 | 4 160 000 |
| ethanol crystals | 1000 mB ethanol | 180  | 6000      |
| filtered sludge  | 1000 mB ethanol | 180  | 9000      |

Its comparator output is 0 while it can melt something and 15
otherwise. Hoppers put in what it melts.

Made on the engineering bench: steel ingots in the corners, a
reservoir on top, base panels either side of a steel gear, a steel rod below.

## Heater

Burns fuel up to a set temperature and passes the heat to the machine
above it, the foundry or the compactor. Its bellows need at least
16 N·m and 8192 W from below; operations follow a = 200, b = 10.

Each operation, while it is below the set temperature, it burns the
hottest of its eighteen fuels that does not overshoot it: a fuel is
worth its burn time over 25 degrees and adds one and a half times
that. A lava bucket leaves its bucket. Every second it moves toward its
surroundings by max((T − T0) / 200, 1) down or max((T0 − T) / 40, 1)
up. Every tick the machine above closes part of the gap to it: a
sixteenth above 100 degrees, an eighth above 16, a quarter above 8, all
of it closer. At 240 °C it sets what stands on it alight for T / 50
seconds, and past 2000 °C it bursts into lava.

The set temperature is typed into its screen. Hoppers put fuel in.

Made on the engineering bench: steel ingots in the corners, iron bars
on top, base panels either side of a tungsten ingot, a combustor below.

## Crystallizer

Takes power on its shaft face, the face away from the player who placed
it, and needs 1024 rad/s and 2048 W. Operations follow a = 400, b = 24.
It holds 8000 mB of a fluid it can freeze, from any pipe on any side,
and freezes a measure of it into an item each operation while it is at
or below the fluid's freezing point: nine tenths of the fluid's
temperature in kelvin, in °C. Its recipes are data (type
`torsion:crystallizing`: a fluid, an amount and a result): 1000 mB of
water into ice, of lava into stone, of ethanol into ethanol crystals.

Every second its temperature moves a quarter of the way to its
surroundings, the last 4 degrees one at a time: the biome's, 5 °C less
beside snow, 15 beside water and 30 beside ice. Dry ice in its coolant
slot takes 40 more, a piece going each second while the crystallizer is
more than 4 degrees above that and one second in twenty otherwise.
Hoppers put dry ice in and take what it froze.

Made on the engineering bench: steel ingots and cooling fins on top,
cooling fins either side of an impeller, three base panels.

## Drying bed

A shallow tray that needs no power. It holds 2000 mB of a fluid it can
dry, piped in at its sides and top, and once it has held a measure for
400 ticks it dries out every measure it holds at once. Its recipes are
data (type `torsion:drying`: a fluid, an amount and a result): 250 mB
of water into salt, 1000 mB of lava into a gold nugget. Hoppers take
what it dried.

Made on the engineering bench: steel ingots down both sides and a base
panel in the middle.

## Honing wheel

Takes power on its shaft face, the face away from the player who placed
it, and needs 256 N·m and 16384 W. Operations follow a = 80, b = 6. It
holds 1000 mB of water, piped in at any side but the shaft's.

Each operation it hones a point of wear out of the blade or tool on it,
for 100 mB of water: anything that takes damage and has a tool's
mining rules, which covers swords, pickaxes, axes, shovels, hoes and
shears. A tool starts with twice its durability in honing, a point
less each point honed (component `torsion:hones_left`), and the wheel
stops at a floor of its durability less half its honing left, rounded
up. A fresh tool can be honed back to new; every two points honed
raise the floor by one, so honing wears tools out in the end.

Hoppers put tools in and take them out once they are down to their
floor. Made on the engineering bench: steel ingots on top, steel
shafts either side of a stone block, three base panels. Named a honing
wheel to keep it apart from the vanilla grindstone.

## Refrigerator

Takes power on its shaft face, the face away from the player who placed
it, and needs 2048 N·m and 32768 W. Operations follow a = 1000, b = 80.
Each operation it chills a block of ice into liquid nitrogen: 100 mB
times the square of how many times 2048 N·m it is given, rounded down,
and at most 2000 mB. It holds 12000 mB, which leaves by pipe at any
side but the shaft's, and stops while a cycle's worth would not fit.

One cycle in four also leaves dry ice: one piece, two one time in four,
four one time in twenty. Hoppers put ice in and take dry ice.

Made on the engineering bench: steel ingots either side of a pipe; a
compressor, a condenser and a diffuser; base panels either side of a
pipe.

## Aggregator

Takes power from below and needs 4096 rad/s and 8192 W. While it is
cooler than the air around it and below 100 °C, it condenses water out
of the air each tick: the square of its torque times the biome's
downfall (0 to 1), at least 2, divided by 80 − 5 log2(ω + 1) ticks,
rounded down, at least 1. It holds 128000 mB, which leaves by pipe at
its sides.

Its own temperature starts at 0 °C and moves a quarter of the way to
the biome's each second, rounding toward it, so it settles a few
degrees short and keeps working; somewhere colder than where it
started, or hotter than 100 °C, it never does.

Made on the engineering bench: steel ingots round a base panel on top;
glass panes either side of a compressor; steel ingots either side of a
steel shaft.

## Wetter

Takes power from below and needs 1024 rad/s and 4096 W. It holds one
item and 1000 mB of a fluid, piped in at its sides by any kind of
pipe, and soaks the item in a measure of the fluid until it turns into
another. Its recipes are data (type `torsion:wetting`: an ingredient, a
fluid, an amount, a result and a time): sand in 500 mB of lubricant
into soul sand over 200, cobblestone in 20 mB of jet fuel into
netherrack over 80.

The time falls by 5 ticks for every multiple of 1024 rad/s past the
first, to at least 1, and progress grows each tick by 1 and 4 more for
every doubling of 1024 rad/s. It only takes a fluid some recipe uses
with the item it holds, and only while it is not soaking. Hoppers put
items in and take them out when it is idle and has been for half a
second.

Made on the engineering bench: steel ingots at the top corners, glass
panes either side of a mixer, steel ingots either side of a base panel.

## Lava furnace

A big oven with eighteen input slots, each over an output slot. It
takes power from below, any speed, at least 2048 W, and holds 16000 mB
of lava piped in at its sides. Once it is at 400 °C, every operation
smelts one of each input it can into the output below it by the
furnace's own smelting recipes, keeping their experience for whoever
takes an output. An operation takes 200 ticks, 150 from 600 °C and half
that from 1000 °C.

Every second it burns 15 mB of lava, which heats its surroundings by
600 °C, and its temperature moves a degree toward its surroundings,
two when it is more than twice as hot or less than half as warm, up to
1200 °C. Above 100 °C it melts ice and snow beside it. Cooling fins
and heaters do not reach it.

Hoppers put smeltable items in and take what it smelted. Made on the
engineering bench: base panels at the corners, furnaces at the sides,
reservoirs in the middle and at the bottom.

## Drop processor

Takes power on its shaft face, the face away from the player who placed
it, and needs 32 N·m and 1024 W. Operations follow a = 300, b = 20.
Each operation it breaks one block item in its input as if it were
mined by hand, without a tool, and keeps the drops: stone gives
cobblestone, glowstone its dust, ores their raw ore or gem. What does
not fit in the output waits, and it breaks nothing more until the
waiting drops have gone into the output. Fortune on it works as on a
tool, and each level of Efficiency divides the ticks of an operation
by 1.3, rounded down.

Hoppers put block items in and take the drops. Made on the engineering
bench: base panels down both sides, steel ingots top and bottom of a
drill bit.

## Auto crafter

Takes power on any face, adding what comes in on all six, and needs 1024
W. It holds eighteen crafting patterns, each over its own output slot;
only crafting table patterns that make something go in. A craft takes
the pattern's ingredients, one for each filled grid square, from the
inventory above. If an ingredient runs short there, it takes it from the
output of another pattern that makes it, crafting more with that pattern
as needed, and so on down; a pattern is never asked for an item it is
itself being used to make. If anything is still missing, nothing is
taken. A craft also needs room in its output and an empty leftover slot:
what the ingredients leave, such as the glass bottle of a honey bottle,
goes into that hidden slot, one for each pattern, and must be taken out
by hopper before the pattern crafts again.

On request, it crafts once from a pattern when the strip above it on the
screen is clicked. Switched to continuous, it tries every pattern each
tick. An output square lights green for a quarter second after it
crafts. The switch on its screen, or a sneaking right click with a
screwdriver, changes the mode.

Hoppers and pipes put patterns in and take outputs and leftovers out.
Made on the engineering bench: steel ingots at the corners and bottom
middle, a crafting table top middle, base panels either side of a
circuit board.
