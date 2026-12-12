# World and farming machines

Machines that work on the land, the plants and the creatures round them.

## Fan

A wooden housing that blows toward the face it points to, set away from
the player who placed it, with its shaft on the face opposite. It needs
1024 W. Its air reaches 8 blocks, one more for each 1024 W past its
least, up to 32, and stops at the first solid block, crops and melons
and pumpkins aside; it still works on that block.

Every tick while powered:

- Whatever stands in its stream, a block across, is driven along it: at
  least a block a tick, and faster by the power, up to 2 MW, times
  0.000125 over the creature's mass and its distance from the fan. The
  mass is taken from its size. What already moves downwind that fast is
  left alone.
- Each block in its path, three across and three up from its own level
  (three by three round its line when it blows up or down), is taken
  now and then: one chance in 600 less 25 for each doubling of its
  speed, but never better than one in 50, and three times as often for
  grass. Cobwebs need 256 rad/s, leaves 4096, short and tall grass,
  ferns and dead bushes 1024, fire and snow layers 64. What it takes
  drops as if broken by hand.
- Ripe wheat, carrots, potatoes, beetroot, nether wart and cocoa in its
  path, at 512 rad/s, drop their yield less one seed and start again
  from the beginning, by the same chance; melons and pumpkins break.
- Cooling fins in its line get a cloud of air, and once a second lose a
  degree, and one more for each 32 kW, up to ten, while warmer than
  their surroundings.
- With fire or lava against the fan, each block of air in its path
  catches fire one tick in 60.

A diffuser used on it widens its stream to three by three, with an
eighth of the push and a block of reach for each 2048 W instead; the
diffuser comes back when the fan is broken.

Made on the engineering bench: an impeller in planks, over a steel shaft
between base panels.

## Sprinkler

A nozzle head hung under a water pipe, which it joins from above only.
It holds 180 mB and uses 3 mB a tick while it sprays. Its reach is the
pressure in the pipe above, the last time that held water, over 80 Pa,
up to 8 blocks; any water in a pipe gives the full 8.

Every second it looks down each column within its reach, from its own
level for 12 blocks, for what to water: fire and farmland stop the look,
as do opaque blocks other than leaves; cactus and sugar cane are watered
and stop it, other crops and berries are watered and let it go on to
the ground under them, and saplings it finds are given a growth tick
then and there. Every tick it sprays, each of these gets its water by
chance, more often near the middle (twice as often at the head, half as
often at the edge of its square):

- fire goes out, one chance in 20;
- farmland is soaked, one chance in 15;
- crops and growing plants get a growth tick, one chance in 80.

Made on the engineering bench, four at a time: a steel ingot over a pipe
over an impeller.

## Lawn sprinkler

A turning head on a stand, fed from a water pipe below, which it joins
from underneath only. It holds 5 mB and uses 1 mB a tick while it
sprays. Its reach comes from the pressure in the pipe below as the
sprinkler's does, up to 8 blocks.

Three times each tick it sprays:

- It picks a column, usually close by: a block out 8 times in 18, two
  blocks 5 times, three 3 times, four once and its full reach once. Down
  that column from its own level for 4 blocks, farmland is soaked and
  stops it, an opaque block stops it, and each plant that can grow gets
  a growth tick one time in eight.
- It picks a column anywhere in its reach and puts out fires down it,
  save those burning on netherrack.

Past 800 kPa in the pipe below, living things on the ground within its
reach and in plain sight of the head take half a point of drowning
damage a tick.

Made on the engineering bench: three pipes over a pipe, over an
impeller between base panels.

## Hydrator

A plank tub sunk among farmland, taking water from pipes on any side
into a 1000 mB tank. On about half of all ticks, with at least 25 mB in
it, it picks one spot on its own level within 6 blocks and soaks it if
it is dry farmland, for 25 mB. Spots are picked by weight, 10 − 1.4
times their distance from the tub rounded, at least 1 and never the tub
itself, so the middle of its square is kept wet and the corners less
so.

Made on the engineering bench: steel ingots either side of a ladder,
planks below, and planks between base panels at the bottom.

## Fertilizer

Driven from below; it needs 1024 W. It holds 6000 mB of water, piped in
from any side but the bottom, and 18 slots of bone meal or compost,
which can be put in from any side but not taken out by machines.

While it has water and something to spread, each tick it picks
4 × ⌊log2 ω⌋ random blocks in a ball of 2 × ⌊log2 τ⌋ blocks round it,
up to 32, and no higher than one block above itself. Every block picked
but air, redstone dust, repeaters and comparators gets a random tick, or
1 + ⌊log2(ω / 1048576)⌋ of them at 1048576 rad/s and over. When the block
is a plant (crops, saplings, stems, cactus, sugar cane, mycelium, vines,
nether wart, cocoa, sweet berries, canola) green sparks show, and one
time in 20 it spends 5 mB of water, and one time in 4 of those an item.

Enchantments on it: each level of Efficiency picks 3 more blocks a
tick; each level of Fortune gives every block picked a random tick
more; each level of Power reaches a block further, still up to 32;
Aqua Affinity spends ⌊level / 2⌋ mB less water, at least 1; and
Unbreaking spends an item one time in 4 + level.

A comparator reads 15 from it when it has nothing to spread, and 0
otherwise.

Made on the engineering bench: an impeller between pipes, a steel
shaft, and a chest between base panels.

## Woodcutter

A housing with a saw on one face, placed facing away from the player,
and the shaft on the face opposite. It needs 64 N·m and 16384 W.

When it has no tree to cut, it looks for a trunk (a log that is not
stripped) in front of its saw, then one block further, then anywhere in
the three by three on its own level in front of it, and takes the tree
standing there: every log of that kind joined to the trunks in that
three by three, on faces, edges or corners, no lower than itself, and
every natural leaf grown from them. A leaf belongs to the tree when the
way to it from a log through other leaves is as long as its own
distance to a log, so a neighbouring crown is left alone. It takes at
most 2048 blocks. Leaves are cut first, then logs, each the nearest
first.

It cuts once each operation, of 40 − 4 × log2 ω ticks, at least 1, and
past 2048 rad/s makes more cuts in one, as other machines do. A cut
block drops what it would when broken by hand; a log adds 1 to 4
sawdust one time in 3. Saplings of the tree go into its own slot, up to
a stack; everything else goes into the inventory below it, and what
does not fit falls at the foot of the column it came from. When it cuts
a log on its own level, it plants a sapling from its slot there, if
one can grow. Saplings of a different tree are moved out of the slot
when it starts on a new kind.

Fortune on it works on what it cuts as on a tool, and each level of
Efficiency divides the ticks of an operation by 1.3, rounded down. With
Infinity it plants a sapling whether or not it holds one, and keeps
none: saplings go out with everything else.

Logs and leaves that grow over its top are broken. Anything standing
on it while it runs takes 4 damage a tick. A comparator reads 15 from
it when there is no trunk in front of it, and 0 otherwise.

Made on the engineering bench: a steel ingot and a saw blade, base
panels, a gear unit and a saw blade, and base panels and a steel ingot.

## Defoliator

Driven from below; it needs 16384 W. It holds 4000 mB of poison, piped
in from the four sides, or poured from potions of poison (plain, long
or strong) put into its potion slot: each one gives 1000 mB while that
fits and leaves a glass bottle in its bottle slot, which machines can
take out.

Each tick it makes 2 × ⌊√ω⌋ passes, each at a random block in a cube of
8 × log2 τ blocks round it, up to 128. A pass that lands on leaves, a
log that is not stripped, or a plant (flowers, grass, crops, saplings,
bushes, vines, cactus, sugar cane, bamboo, cocoa) breaks it, dropping
what it would drop, and spends 1 mB of poison. Living things within 3
blocks of a block it breaks are poisoned for 50 ticks at level IV and
take half a point of damage.

Poison is also a fluid of its own, which buckets, pipes and reservoirs
carry.

Made on the engineering bench: two pipes, steel ingots either side of a
pipe, and an impeller between base panels.

## Aerosolizer

Driven from any side, the power of all sides added; it needs 16384 W.
It has nine chambers, each under a slot. A potion put in a slot is
poured into the chamber above it, leaving a glass bottle that machines
can take out, if the chamber is empty or holds the same potion and has
room: a chamber holds 64 doses, a long potion gives 3 and any other 1.
What a chamber holds is the potion's first lasting effect and whether
it was the strong one; potions with only instant effects are not
poured.

The room is the box reaching out from it along each axis to the first
opaque block, at most 128 blocks. A chamber holding a potion that n
chambers hold mists every ⌊20 / n⌋ ticks, giving everything living in
the room that effect for 100 ticks at level n, so a potion held twice
works at level II. Every 2400 ticks each chamber loses a dose, and an
emptied chamber takes any potion again.

A comparator reads 15 times its doses over the most it could hold.

Made on the engineering bench: an impeller ringed by reservoirs, base
panels at the corners.

## Mob harvester

Driven from any side, the power of all sides added; it needs 4096 W.
It remembers the player who placed it. Over its top stands a beam one
block wide and 2 + ⌊P / 524288⌋ blocks tall, at most 6. Every tick each
living mob in the beam other than a villager is struck as if by its
owner, for ⌊6 log₂(2 + P / 8192)⌋ damage, and held still. Kills count
as the owner's, so mobs drop experience and the loot only a player's
kill gives; when the owner is not about, a stand-in under the owner's
name strikes instead.

Enchantments on it: each level of Sharpness adds 2 damage; Fire Aspect
sets each mob struck alight for 2 seconds a level; with Silk Touch one
blow in 20 knocks off a head from a zombie, skeleton, wither skeleton,
creeper or piglin; Looting works as on the striker's sword, the stand-in
striking whenever it is there; and with Infinity a mob drops all it
wears and holds.

Made on the engineering bench: an igniter over an ender pearl, between
two columns of base panels.

## Autobreeder

Driven from below; it needs 16384 W, and reaches 8 blocks round it, a
block more for each 2048 W over that, at most 24. Its 18 slots take
anything in the item tag torsion:breeding_feed, which gathers the
vanilla animal food tags and canola husks; machines cannot take it
back out.

Each tick it looks at every grown animal in reach that is not on the
mend from breeding, not told to sit, and eats something in its slots
(the animal's own food, or canola husks for the animals in the entity
tag torsion:eats_canola_husks: sheep, cows, chickens and pigs). One
within 2.4 blocks of its centre that can fall in love, and is tame if
it can be tamed, is put in love and one of its food is used. Once a
second those farther out and not yet in love are called towards it.

A comparator reads 15 when it holds no feed.

Made on the engineering bench from five base panels, in a trough.

## Bait box

Driven from any side, the power of all sides added; it needs 32768 W,
and reaches 8 blocks round it, a block more for each 4096 W over that,
at most 24. Its 27 slots take anything, from any face.

The data map torsion:bait gives a kind of mob its lure and its
repellent, each an ingredient. Every 4 ticks each mob within reach
whose repellent it holds is driven off, else each whose lure it holds
is drawn in, at most once a second for each mob and never one told to
sit. A mob drawn in walks to it; one driven off walks to a spot up to
16 blocks away from it and drops what it holds in its hand, which
cannot be picked up for 200 ticks. Blazes, ghasts, squid and slimes in
the air are pushed instead at 0.02 of their offset from it a tick,
blazes four times as hard across, and bats at 0.1.

One tick in 20 an egg it holds hatches into a chicken by it while fire
is on one of its faces; with lava on one too, the egg is cooked into
its slots instead.

A comparator reads 15 when nothing it holds lures or repels any mob.

Made on the engineering bench: an autobreeder ringed by iron bars.

## Spawner controller

Sits on a monster spawner, which is driven from its four sides, the
power of all four added; it needs 131072 W. Its delay is the one asked
for on its screen, but no shorter than 800 − 40⌊log₂ ω⌋ ticks, and at
least 1; a delay of 0 leaves the spawner to itself, as does too little
power.

While it runs the spawner, it counts its delay and then runs one of
the spawner's cycles itself, as the spawner would but with no player
needed near it and no limit on how many mobs are about; the mobs it
spawns never despawn. The spawner's own countdown is held above 1 so
it cannot spawn as well. The count stands still while 99 or more of the
spawner's mob are within 16 blocks across and 24 up and down.

Silenced from its screen, or while the spawner has a redstone signal,
it holds the spawner's countdown at 5 so it never spawns.

Made on the engineering bench: a circuit board between base panels,
a gold ingot between obsidian, glowstone at the feet.

## Area igniter

Takes power from any side, all six added, and needs 32768 W at 1024
rad/s. Its eighteen slots take fuel, and of the fuels it holds all the
parts of, it burns the hottest:

| fuel     | parts                          | °C   |
| -------- | ------------------------------ | ---- |
| wood     | planks or a log                | 400  |
| coal     | coal or charcoal               | 600  |
| blaze    | blaze powder                   | 800  |
| lava     | a lava bucket                  | 1200 |
| thermite | aluminum powder and iron ingot | 2500 |

Every 40 ticks its heat drifts toward the air round it, falling by
ln of the difference or rising by a 24th of it, and if it is below the
fuel's heat it burns one of each part and rises a quarter of the way
to it. A lava bucket leaves its bucket. It never goes past 2500 °C.

Its reach is 16 blocks, plus √(2T) rounded up to a multiple of 8,
across, and half that up and down. While it holds fuel, every tick it
heats 1 + T/50 blocks picked at random in reach: ice thaws to water and
snow goes above 0 °C, water boils away above 100 °C, and from 300 °C
fire starts in air beside anything that burns. From 280 °C, the
burning point of fat, everything living in reach catches fire.

A comparator reads 15 while it holds no fuel it can burn. Nothing can
be taken out through its faces.

Made on the engineering bench: a combustor ringed by gold ingots, with
obsidian in the corners.

## Floodlight

Faces any of the six ways, set when placed and turned with the
screwdriver, and is driven through the face behind it; it needs
1024 W. It lights the open line ahead of it out to 128 blocks, or to
the first block light cannot pass. Fitted with a lens, used on it and
dropped again when it is broken, the light spreads into a cone: one
block at the first step, then one block wider each way at the second
and every third after it, out to 24 blocks.

Every 8 ticks it lays full light in the air of its path, so air opened
in the path later is lit too. While it lays hidden light, the path is
dark to the eye but light to the world; switched with the screwdriver
while sneaking, it lays a visible beam instead, which goes out when
anything is set beside it. When its power, way or reach changes, or it
is broken, it takes up what it laid before.

Made on the engineering bench: iron, steel and obsidian across the
top, glass, glowstone and gold through the middle, iron, a base panel
and obsidian across the bottom.

## Light bridge

Faces one of the four ways along the ground, set when placed and
turned with the screwdriver, and is driven through the face behind
it. It works only while light of 13 or more falls on its top face. Its
range is 128 blocks at 32 MW (33554432 W), and shorter in proportion
below that: 128 × P / 33554432, rounded down.

It lays a light deck ahead of it, one block further each tick up to its
range, over air and anything that can be built over, and stops at the
first block that cannot. A light deck is a thin floor of hard light
that gives off light 7; mobs and players stand and walk on it, but it
cannot be broken, pushed or picked out by the cursor, and drops
nothing. Decks of a crossing bridge are taken over. When its range
falls, or it is broken, it takes up the deck it laid beyond the new
range.

Made on the engineering bench: gold, glass and gold across the top,
a base panel, glass and steel through the middle, two base panels and
a diamond across the bottom.

## Beam mirror

Needs no power. Faces one of the four ways along the ground, set when
placed and turned with the screwdriver, and works only with open sky
over it. It throws sunlight 2^(7(1 − d/11)) blocks ahead, rounded down,
where d is the sky's darkening (0 at a clear noon, 11 at night), up to
128 and no farther than the first block light cannot pass; at 1 block
or less it throws none.

It keeps the open cells of that path at full light, as the floodlight
does, and once a second sets alight, for 10 seconds, anything in the
path that burns in daylight. When the reach or its way changes, or it
is broken, it takes up the light it laid.

Made on the engineering bench: a mirror over a steel ingot over a base
panel.

## Weather controller

Driven from below with 32768 W, and works only with open sky over it.
Its eighteen slots take the parts of its charges: sawdust or wood dust,
silver iodide, redstone and glowstone dust. The charge it would fire
is sawdust if it holds any, which clears the sky; otherwise silver
iodide, which brings rain, with redstone for thunder or, failing that,
glowstone dust for a storm.

When the weather is not already what its charge makes, it fires the
charge: one of each part is shot up out of sight with a bang, the
weather is set for vanilla's own spans of clear sky, rain or thunder,
and it rests 200 to 599 ticks before it fires again. A storm is thunder
that it keeps up while it is driven, striking lightning about once a
second somewhere within 64 blocks.

Made on the engineering bench: steel in the top corners, a daylight
detector between steel ingots, and a circuit board between base
panels.

## Chunk loader

Driven from below, it needs 2^21 rad/s. At that speed it keeps its own
chunk loaded, and for every 524288 W its power runs past 2097152 it
keeps one more ring of chunks round it, up to eight: a square of
seventeen chunks a side. Below the speed it lets them all go, as it
does when broken. The chunks it holds keep ticking, but mobs do not
spawn in them on that account.

Made on the engineering bench: a bedrock shaft between nether stars,
another between steel ingots, and a bedrock 16:1 gear unit between
base panels.

## Bedrock breaker

Bores the way it faces, driven from behind with at least 16384 Nm and
4 MW. Each step takes 600 - 30 log2(omega) ticks, at least one: 240 at
4096 rad/s. Its head starts on the block in front. Bedrock there turns
into a bedrock slice; each step wears a sixteenth off the slice from
the breaker's side, and the last one takes it away as two bedrock
dust. Anything else in the way that can be broken goes at one step
without a drop; anything soft is passed through, the head moving on at
most one block a step, so a breaker can work down a shaft of air and
water to the next solid block. It stops at blocks that cannot be
broken, at the bottom layer of the world, and at unloaded chunks.

Dust goes into an inventory beside the breaker if one takes it, else
its own slot, and on the ground once that is full; it will not start a
step while its slot has no room for more. Hoppers cannot take from it.

Bedrock slices cannot be broken and drop nothing; only their worn
shape stands in the way of anything moving.

Made on the engineering bench: base panels down the left, diamonds and
tungsten ingots top and bottom, and steel beside obsidian in the
middle.

## Pile driver

Turned by shafts on either end of its axis, their torques added, it
needs 80000 Nm and 16384 W for each block its hammer falls: the layer
under it first, deeper as it goes. A blow comes every 300 ticks at
just that power, and as much sooner as the power is greater, down to
every tick.

Each blow strikes the 5x5 layer under the hammer, less its corners.
Stone crushes to cobblestone, deepslate to cobbled deepslate and stone
bricks to cracked stone bricks before a further blow breaks them;
obsidian takes five blows; anything else that can be broken breaks at
once, dropping as if mined. Fluids and unbreakable blocks are left.
The shock also breaks glass up to four blocks under the struck layer,
glowstone three, netherrack two and wool one. Once the layer holds only
air and fluids the driver stands a pile in it and strikes the next
layer down, falling at once through any air beneath.

Every blow kills whatever stands under the hammer, throws up anything
on the ground within 26 blocks, the nearer the higher, and leaves
players within 15 blocks dizzy for seven seconds. Within five blocks
glass, glass panes and glowstone shatter; cactus, sugar cane, vines,
lily pads, saplings, grass, flower pots and heads pop off; ice melts to
water, dropping ice; cobwebs drop string; sand and gravel with nothing
under them fall; and paintings and item frames come down.

Breaking the driver takes its piles out of the hole. Made on the
engineering bench: base panels at the corners, a steel 8:1 gear unit
above and a drill bit below a tungsten flywheel core, between steel
shafts.

## Block filler

Holds one stack of blocks and lays them into the open space below it:
the space under it and every air or liquid space joined to that one,
within 16 blocks across and anywhere beneath it. Lowest first, then
nearest, like the liquid spiller. Liquids, flowing or still, are laid
over. A block is laid every 22 - 2 log2 omega ticks, at least one; it
takes 1024 W from any side, 2048 W for blocks mined with a pickaxe and
4096 W for metal ones. A block that cannot stand where its turn comes
is skipped there.

Only blocks without contents of their own are taken: chests, furnaces
and other blocks that hold a block entity are refused. Hoppers and
pipes fill it from any side; nothing is taken out but by hand. Made on
the engineering bench: a chest in a ring of seven steel ingots, open at
the bottom.

## Line builder

Faces any of the six ways and takes its shaft on the face opposite:
1024 Nm and 131072 W. Every 40 - 2 log2 omega ticks, but no quicker
than every three, it rams the first block from its nine slots into the
space in front, pushing the solid line already there one block further.
The line runs from the block in front up to the first soft block, which
the last block of the line takes the place of; it may be up to 512
blocks long. Nothing moves when the line is longer, runs into an
unloaded chunk or the edge of the world, or holds a block with a block
entity or one that cannot be broken.

Its slots take blocks without contents of their own, from hoppers and
pipes on any side. Made on the engineering bench: steel ingots round a
piston, a bedrock alloy ingot above it, a steel 2:1 gear unit between
base panels below.

## Lamp

Runs off a tension coil in its one slot instead of a shaft, like the
other spring machines: each turn of charge lasts it 120 ticks on a
plain coil and sixteen times as long on a bedrock one. While it has
charge and no redstone signal, it fills the air with full-bright light
along the six axes out to 12 blocks, and along the twelve diagonals at
every second block out to 9, refreshing them every second; it never
lights a space with anything in it. A redstone signal turns it off and
stops the coil. When the coil runs down, a signal comes, or the lamp is
broken, the lights go out.

Its slot takes coils from hoppers and pipes on any side and gives up
only run-down ones. Made on the engineering bench: steel ingots at the
corners, clear glass at the edges and glowstone in the middle.

## Borer

Faces one of the four ways and takes its shaft on the face opposite.
Its menu holds the face it cuts: a grid 7 across and 5 high, its bottom
row on the borer's own level and its middle column in line with it. On
its first step it cuts the whole grid, to give itself room; after that
only the cells set, one block further on each step. It does nothing
until a cell is set.

A cut takes 720 - 40 log2 omega ticks, at least one, or five ticks when
every cell in the face is air. It needs 640 W for each unit of hardness
in the face, and for each block ten times its hardness rounded up to a
power of two in Nm; air and liquids cost nothing. When a cell holds a
block that cannot be broken or a Torsion machine, lies in an unloaded
chunk, or the face is past the world border, or the power or torque is
short, it jams: it stops, rumbles, and a comparator reads 15 off it.

Each cut block drops as if mined, its contents with it, into an
inventory beside the borer or out on top; with drops off, all of it is
destroyed. Sand and gravel in the roof over the top cell of a column
are packed into sandstone and stone so they cannot fall in. Without
power it forgets how far it has gone and starts over at the first
step, passing quickly through the tunnel it has cut; a button does the
same. Made on the engineering bench: steel ingots over a drill bit, a
steel 2:1 gear unit and a circuit board, on base panels.

Fortune and Silk Touch on it work on what it cuts as on a tool. Each
level of Efficiency divides the ticks of a cut by 1.3, rounded down,
though not the five of a cut through air. Each level of Sharpness takes
a half off the ten times hardness a block's torque comes from, before
rounding up, and with any Sharpness no block needs more than 1024 Nm,
halved for each three levels.

## Sonic borer

Faces any of the six ways and takes its shaft on the face opposite:
4096 Nm and 65536 W. While it has them it builds up air pressure, 1 kPa
a tick for each 65536 W. Above the air outside, 101 kPa, or 2000 kPa
where water boils away, the pressure bleeds off 1 kPa a tick and 1 more
for each 384 kPa over; below it, it creeps up 1 kPa a tick.

At 400 kPa, while powered, it spends 400 kPa on a blast. The blast looks
along its way for the first plane 7 by 7 square, centred on its line,
with anything in it, up to 512 blocks off, and breaks every block of
that plane out, dropping as if mined, a spawner whole with its creature
as a spawner item; living things within three blocks of the plane's
centre take a point of damage. Where a plane on the way holds a block
that cannot be broken, a liquid, blast shielding or an unloaded chunk,
the blast is spent with nothing broken. A comparator reads the pressure,
15 at 1000 kPa.

Past 1000 kPa it bursts: it is gone, with seven explosions of power 4
at its place and on each side of it. So it bursts on more power than
its blasts can spend, about 26 MW, and anywhere water boils away it
bursts within a minute whatever is done. Made on the engineering
bench: steel ingots over iron bars, a compressor and a pipe, on base
panels.

## Terraformer

Takes 1024 W or more on any side, and works only while it has a
redstone signal. It is set, in its screen, to a biome it can make from
the biome under it; the table below gives the changes it knows, each
with the power it needs on top, the water it spends and the items it
must have on hand, each used up with the chance given.

Every operation, 800 ticks less 40 per doubling of shaft speed, at
least one, it picks at random a 4x4 column within 16 blocks of it, on
any side, whose surface biome can be changed into the one it is set to,
and changes it: every 4x4x4 cell of that column whose biome is the
surface's becomes the new biome, so caves below keep their own. Later
variants count as the biome they come from: sunflower plains as plains,
flower forest as forest, warm, lukewarm and cold oceans as ocean, and
so on. Where the power, water or items are short nothing changes.

With a diamond anywhere in its stock, which it keeps, it also lays the
new biome's ground across the column: the top block, and up to three
blocks of filler under it, of grass, dirt, sand, red sand, mycelium,
podzol or terracotta become the new biome's (sand over sand in desert,
red sand over terracotta in badlands, mycelium in mushroom fields,
podzol in old growth pine taiga, grass over dirt elsewhere), snow is
laid on top in snowy biomes and cleared from others, and still water on
top freezes in frozen ocean and thaws out of it.

It holds 27 stacks, takes items from hoppers and pipes on any side but
gives none back, and holds 24000 mB of water from pipes. Made on the
engineering bench from steel ingots, an LCD screen, impellers, a
circuit board and base panels.

A tile selector used on a terraformer links to it. Used then on any
block in the same dimension while the terraformer is loaded and has no
redstone signal, it chooses for it the 4x4 column holding that block,
however far off. A terraformer with columns chosen works those alone, in
place of the columns in its reach, and keeps them when the world is
saved; the selector used crouching on its own terraformer clears them.
The selector is crafted from lapis lazuli over redstone between steel
ingots, over an ender pearl between steel ingots.

| From | To | Power | Water | Items, and chance each is used up |
| --- | --- | --- | --- | --- |
| Desert | Savanna | 65,536 W | 30 mB | short grass 50%, acacia sapling 5% |
| Savanna | Plains | 32,768 W | 20 mB | short grass 30% |
| Plains | Forest | 131,072 W | 10 mB | oak sapling 50%, birch sapling 20% |
| Forest | Jungle | 262,144 W | 50 mB | oak sapling 40%, oak sapling 60%, fern 30% |
| Plains | Swamp | 32,768 W | 100 mB | oak sapling 10%, red mushroom 5%, brown mushroom 15% |
| Swamp | Ocean | 131,072 W | 500 mB | - |
| Ocean | Frozen ocean | 1,024 W | - | ice 100% |
| Plains | Windswept hills | 65,536 W | - | oak sapling 5% |
| Plains | Snowy plains | 8,192 W | - | snow block 100%, oak sapling 5% |
| Snowy plains | Plains | 524,288 W | - | short grass 70% |
| Ocean | Mushroom fields | 1,048,576 W | - | dirt 100%, mycelium 100%, red mushroom 90%, brown mushroom 90% |
| Mushroom fields | Windswept hills | 262,144 W | - | grass block 12%, oak sapling 5%, short grass 25% |
| Forest | Taiga | 131,072 W | - | spruce sapling 25% |
| Forest | Snowy taiga | 131,072 W | - | snow block 30%, spruce sapling 25% |
| Forest | Dark forest | 65,536 W | 40 mB | dark oak sapling 50% |
| Forest | Birch forest | 32,768 W | - | birch sapling 25% |
| Taiga | Snowy taiga | 32,768 W | - | snow block 30% |
| Taiga | Snowy plains | 65,536 W | - | snow block 100%, oak sapling 5% |
| Taiga | Forest | 131,072 W | - | oak sapling 40%, birch sapling 10% |
| Taiga | Old growth pine taiga | 32,768 W | 20 mB | spruce sapling 10% |
| Snowy plains | Frozen ocean | 32,768 W | 100 mB | ice 100% |
| Plains | Savanna | 65,536 W | - | acacia sapling 5% |
| Savanna | Desert | 65,536 W | - | sand 100%, sandstone 50%, cactus 10% |
| Forest | Plains | 262,144 W | - | short grass 80% |
| Jungle | Forest | 65,536 W | - | oak sapling 50%, birch sapling 20% |
| Swamp | Plains | 262,144 W | - | short grass 80%, dirt 80% |
| Ocean | Swamp | 524,288 W | - | oak sapling 10%, red mushroom 5%, brown mushroom 15%, grass block 12% |
| Frozen ocean | Ocean | 524,288 W | - | - |
| Windswept hills | Plains | 262,144 W | - | short grass 60% |
| Snowy plains | Taiga | 65,536 W | - | spruce sapling 40% |
| Frozen ocean | Snowy plains | 65,536 W | - | oak sapling 5%, dirt 100%, grass block 12% |
| Desert | Badlands | 32,768 W | - | clay 20% |
| Ocean | Deep ocean | 1,024 W | 200 mB | - |
| Badlands | Desert | 16,384 W | - | sand 50%, sandstone 10% |
| Dark forest | Forest | 32,768 W | - | oak sapling 50%, birch sapling 20% |
| Birch forest | Forest | 32,768 W | - | oak sapling 50% |
