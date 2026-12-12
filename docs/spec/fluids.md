# Fluids

How fluids move between Torsion's machines.

## Pipes

Three kinds of pipe, each holding one fluid at a time:

- pipe, of steel: water, lava and any fluid that is neither a fuel nor
  lubricant;
- fuel line, of obsidian: ethanol and jet fuel;
- lubricant hose, of wood: lubricant;
- bedrock pipe: any fluid.

A pipe joins pipes of its own kind, machines that take a fluid it carries
on the face it touches (see "Machine ports"), and blocks of other mods
that offer a fluid handler on that face. Pipes of different kinds do not
join, except that steel and bedrock pipes join each other. A pipe takes
a fluid only while it is empty or already holds that fluid.

Every tick a pipe first draws from each joined neighbour, then gives to
each, both in the order down, up, north, south, west, east:

- from a pipe holding more, a quarter of the difference;
- to a pipe holding less, a quarter of the difference, never leaving
  itself less than 5 mB;
- to a machine, a quarter of what it holds, never leaving less than 5 mB,
  as much of that as the machine takes;
- from a tank of another mod, a quarter of the difference between that
  tank and the pipe.

Other mods' tanks are filled only from a pipe's sides and drawn from only
above and below it.

The pressure inside is 101 300 Pa plus 24 Pa per mB; a gas instead adds
128 Pa for every bucket times its temperature in kelvin times its density
over 1000. Above 2 400 000 Pa, about 95 800 mB of a liquid, the pipe
bursts and becomes a source block of its fluid, or air for a fluid
without one. A bedrock pipe never bursts.

Its contents are as hot as the fluid, in kelvin less 273, or less 425
above 750 K. Contents at 100 °C or more heat each block around the pipe
one tick in 60, as the gas turbine's exhaust does. A steel pipe whose
contents pass 2500 °C melts, and every steel pipe joined to it, up to
4096 blocks, turns to lava with it; a bedrock pipe does the same past
5000 °C.

Hoses burn like planks. A burning hose sets each hose beside it alight
two times in three, within half a second to two seconds, or within
quarter of a second to a second when it holds lubricant; a hose holding
lubricant bursts one time in four into a small explosion that starts
fires but breaks no blocks.

Used with an empty hand, a pipe shows what it holds. Each face of a pipe
or fitting has a glass window, through which its fluid shows while it
holds any.

Each kind is made 16 at a time on the engineering bench: three columns
of its wall material either side of a column of glass, steel ingots for
the pipe, obsidian for the fuel line, planks for the hose, bedrock
alloy ingots either side of blast glass for the bedrock pipe.

## Fittings

Four fittings carry any liquid at any pressure and heat, and join every
pipe, fuel line and hose; of the fittings, only a valve and a separator
join each other.

- A valve passes liquid along like a pipe. With a redstone signal it
  also draws from the machines and tanks it touches. It never fills
  them.
- A bypass passes liquid along without reaching machines or tanks at
  all, and joins another bypass only when one was placed against the
  other, so bypasses can run side by side.
- A separator takes from pipes at its four sides and gives only to the
  pipe below it, or above it with a redstone signal. It does not reach
  machines.
- A suction pipe draws from the machines and tanks it touches and gives
  only to pipes, taking nothing from them.

Each is made four at a time on the engineering bench: a valve from
steel ingots, glass and redstone blocks, a separator the same with
lapis blocks, a bypass from sandstone and glass, a suction pipe from
nether bricks and glass.

## Pipe pump

Set in a run of pipe, it draws from the pipe behind it and drives into
the pipe it points to, which must be able to join the first and carry
its liquid. Power comes in on any of its four other sides: their
torques add while they turn at one speed, and nothing turns it when
they differ. At 4096 rad/s and 4096 W or more it moves a quarter of its
speed in mB a tick, as much as the pipe behind holds. It points away
from the player who placed it.

Made on the engineering bench: steel ingots above and below, pipes
either side of an impeller.

## Bucket filler

Holds eighteen fluid containers (buckets and anything else that holds
liquid as an item) and a 24 000 mB tank of any one liquid, piped in or
out at its four sides. It takes power on any side, the torques adding
while they turn at one speed, and needs 512 rad/s and 2048 W; each
cycle takes 200 − 20·log2(ω) ticks, at least one.

A button switches it between two modes. Filling, pipes feed the tank
and each cycle every empty container takes what it holds; hoppers draw
out only full ones. Emptying, one full container a cycle pours into the
tank if there is room for all of it and the liquid matches, pipes draw
from the tank and hoppers draw out only empty containers. What a
container turns into goes to another slot, and a container stays as it
is when there is no room for that.

Made on the engineering bench: a chest in a ring of pipes and steel
ingots.

## Filling station

Fills items that carry tanks of their own, the fuel tank, the jetpacks
and the decorative tank, from a 32 000 mB tank of any one liquid. Its
shaft comes in at the back, and it needs 1024 W; each tick it pours 4 mB
for each doubling of the speed, 4·⌊log2 ω⌋, at most what the tank holds,
into the item in its filling bay if the item takes that liquid. An item
waiting in the input slot moves into the empty bay, and a full one moves
out to the output slot when that is empty.

Pipes feed the tank at the top and the sides other than the shaft's,
and draw from it below. Ethanol crystals in its fuel slot make 1000 mB
of ethanol each when there is room and the tank holds ethanol or
nothing; a container with liquid in it pours all of it in if there is
room for all and the liquid matches, the emptied container staying in
the slot. Hoppers put items to fill in and fuel in, and draw out only
what is finished. A comparator reads 0 while it has an item it can
fill, and 15 otherwise.

Made on the engineering bench: pipes above and below, an impeller with a
reservoir beside it, steel and a base panel at the back.

The fuel tank holds 16 000 mB of ethanol or jet fuel, one or the other.
Used on a machine, it pours all it can into whichever of the machine's
tanks takes it, the face it is used on tried first; empty, it draws
ethanol or jet fuel from a tank that gives it out. It is crafted from
glass in a ring of base panels, with steel at the corners and a pipe at
the bottom.

## Liquid spiller

Pipes feed its 4000 mB tank from any side but below, with any liquid
that can stand in the world as a block. It takes power on any side,
torques adding while they turn at one speed, and needs 1024 W, or 512 W
per 1000 of the liquid's viscosity when that is more.

With a bucket's worth held it surveys the open space joined to the
block under it: air and its own liquid still flowing, at most 16 blocks
across from it either way, below it and above the floor of the world.
It fills those spaces lowest first and nearest first within a level, a
bucket each cycle, where a cycle takes 22 − 2·log2(ω) ticks for water
and scales with viscosity, between a quarter and four times that. It
surveys again once it has filled what it found, and a space no longer
open when its turn comes is passed over.

Made on the engineering bench: a pipe between steel ingots, over two
more ingots as legs.

## Spillway

A steel chute that needs no power, open toward where the player looked
when placing it, with an 8000 mB tank of water that pipes draw from
underneath.

When water stands at its open end and water still flows in the block
above that, it is a waterfall, and the spillway takes 50 mB a tick.
Otherwise it surveys the water sources joined to the open end, from
the chute's own level to 24 above it and 64 to either side, and drains
them highest first and nearest first within a level, one a tick while
its tank has room for a bucket. What it has drained stays empty until
the whole survey is drained. Water that runs onto the chute is
swallowed.

Made on the engineering bench: base panels, steel ingots and a pipe.

## Machine ports

Machines only take fluid from pipes; none gives it back. Other mods reach
the same tanks on the same faces. The back of an engine is the face away
from its output.

| machine                                   | fluid     | faces       |
| ----------------------------------------- | --------- | ----------- |
| steam engine                              | water     | back        |
| performance engine                        | water     | back        |
| gasoline and performance engines          | ethanol   | bottom      |
| hydrokinetic engine                       | lubricant | back        |
| microturbine, gas turbine                 | jet fuel  | bottom      |
| stone, steel, tungsten, diamond gearboxes | lubricant | all but top |
| CVT, high-ratio gearbox                   | lubricant | all         |
| bus controller                            | lubricant | top, bottom |

## Pump

Takes power on its shaft face, the face away from the player who placed
it, and needs 8 N·m and 1024 W. It draws the pool of liquid under it:
every source block joined to the one below it, within 16 blocks across
and two layers deep, taken furthest first and found again when that
list runs out. An operation follows a = 300, b = 30 and takes one source
into its 24000 mB tank. Water yields a bucket, doubled at each of 16,
64, 256, 1024 and 4096 times the least power; other liquids yield a
bucket. A waterlogged block gives up its water and stays.

It holds one liquid at a time and gives it to pipes at its other three
sides. While it runs, whatever stands in its intake below takes 5
damage a tick, and every tick a creature there is still alive wears the
pump; after 400 it gives out for good, until it is broken and placed
again.

Made on the engineering bench: steel ingots either side of a glass pane
on top, pipes either side of an impeller, base panels either side of a
pipe below.

## Reservoir

An open steel tank holding 64000 mB of any one liquid. Pipes put it in
at the sides and take it out below; nothing trades through the open
top. A player fills it from a bucket or other container, or fills the
container from it, and lays a glass pane over it as a lid.

Reservoirs side by side join, the wall between them falling away,
unless they hold different liquids. Every tick a reservoir takes half
the difference from each fuller reservoir beside it that holds its
liquid, or any liquid while it is empty. A comparator reads 15 when it
is full.

Without a lid, rain falling into it adds 25 mB of water a tick to one
holding water or nothing, and a creature standing in it feels the
liquid: liquids over 500 K hurt it as lava for 4 and set it alight for
12 seconds, liquids under 250 K freeze it for 1, water puts it out,
jet fuel poisons it for 10 seconds, and ethanol leaves it nauseous, a
tick longer each tick up to 30 seconds. A burning creature in ethanol
or jet fuel sets off an explosion of strength 4 that takes the
reservoir with it.

Every second, or every second and a half with a lid, a reservoir that
is not walled in by reservoirs on all four sides or by solid blocks all
round heats or cools the blocks within 2 of it toward its liquid: one
at distance d from it reaches the surroundings' temperature plus half
the difference divided by d + 1. Ice and snow melt above 0 °C and still
water freezes below it; water boils and kindling burns as near any
other great heat. Ethanol or jet fuel in one beside fire or lava, or
in surroundings at 300 °C, explodes the same way.

Broken, it keeps its liquid and lid. Made on the engineering bench from
seven base panels in a U.

## Decorative tank

A glass block that shows a fluid. The item takes 25 mB of any liquid at
a filling station; placed full, the tank shows that liquid, and placed
otherwise it stands empty. Broken, it drops with its liquid and its
settings. Tanks side by side join, the frame giving way between them and
their liquid running on into a neighbour that holds the same. A tank
holding a glowing liquid gives that liquid's light.

Four settings, each turned over by crafting the tank with its item, the
liquid kept: glass panes for clear glass, any dye to show the liquid
without its tint, glowstone dust for full light whatever it holds,
obsidian for a frame of obsidian that stands up to explosions
(resistance 600 000) and takes twice as long to break. Several items at
once turn over each setting once.

It breaks at 0.35 with any tool or none and has resistance 2. Four are
made from steel ingots at the corners and glass panes between.

## Liquid nitrogen

At 77 K, from the refrigerator. It runs in steel and bedrock pipes.
