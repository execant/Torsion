# Detection, display and defence

Machines that watch the land round them, show what they find, and guard
it.

## Self-destruct mechanism

Takes power on any side. Once it has had any, losing it all sets it
off: each tick without power it sets off a blast of power 3, with fire,
at a random spot up to 6 blocks off it on each axis, which spares the
mechanism itself, under a shower of lava sparks. Power coming back
holds the count where it stands. After the 32nd small blast it heats
everything within 6 blocks to 1000 C, so ice and snow melt, water
boils off and what burns catches fire, and goes up in a blast of power
12, with fire, that takes the mechanism with it. Made on the
engineering bench from steel ingots, TNT, a circuit board and a steel
shaft.

## Smoke detector

A flat disc hung from the top of its space, run off a tension coil: a
turn of charge lasts 1200 ticks, as many times longer as the coil is
stiff. While it has charge it looks for fire within 8 blocks on each
axis every 10 ticks; while it finds some it sounds every 4 ticks and
gives a full redstone signal to every side. With 8 turns or fewer left
on its coil it chirps every 600 ticks instead. With no charge it is
silent and gives no signal. Run-down coils come out from below, so a
hopper can swap them. Made on the engineering bench from a smooth stone
slab, redstone and a note block.

## Particle emitter

Run off a tension coil, a turn of charge lasting 600 ticks. While it
has charge it puffs three particles a tick at random points in the
column one block across, two to six blocks above it: smoke, large
smoke, flame, hearts, notes, portal, enchanting glyphs, cloud, lava
sparks, splash, critical hits, enchanted hits, happy or angry villager,
explosion, firework sparks, snowball puffs or witch magic, as chosen in
its screen. Set to wait for redstone, it puffs only while it has a
signal, though its coil runs down either way. Made on the engineering
bench, four at a time, from steel ingots, a dispenser, base panels, a
circuit board and an impeller.

## Firework machine

Driven from any side, it needs 65536 W at 4096 rad/s. Every
⌊300 − 16·log2 ω⌋ ticks, at least 1, it sends up a rocket from 1.25
blocks above its middle, if it holds paper, dye and two gunpowder, or
gunpowder and a firework star. Its comparator output is 15 otherwise.

With no star in it, it makes one up from a random dye it holds, a
gunpowder and, if it holds any, a random one of a fire charge (large
ball), gold nugget (star), feather (burst) or head (creeper); then on
a coin toss each, a diamond for a trail, glowstone dust for a twinkle
and a further random dye to fade to. With a star, it takes one of its
stars at random instead, and needs paper and gunpowder too. The
rocket takes one to three gunpowder for its flight, as many as it
holds up to a random count, and a paper; without paper it sends
nothing up.

Each item it takes is used up only one time in 1 + n/8, where n is
how many times the least power it is given, and never with Infinity
on it. It holds 27 stacks and takes only firework ingredients;
nothing can be pulled out of it but by hand. Made on the engineering
bench from six base panels, an eye of ender, a dispenser and redstone.

## Music box

Sixteen channels of notes, played on side by side. A note has a
length: whole (48 ticks), half (24), quarter (12), eighth (6) or
sixteenth (3); a pitch, in semitones from F♯2 to F♯6, or none for a
rest; and a voice: harp, bass, pling, bass drum, snare or hi-hat, the
note block's own sounds. A sound spans two octaves, so harp notes
below it are played an octave up on the guitar and above it two
octaves down on the bell, bass notes above it an octave down on the
guitar, and other pitched notes out of reach an octave nearer. Each
note sounds at volume 2.

Driven from any side with 1024 W or more, it plays its channels over
and over; below that, a rising redstone signal plays them through
once. Each channel moves on to its next note when the last one has
run its length, and all start over together when every channel has
played out.

Its screen adds notes to the chosen channel from a keyboard of four
octaves, at the chosen length and voice, and has buttons to add a
rest, take back the last note, clear the channel or every channel, and
put in a demo tune and play it through once. A channel holds at most
4096 notes.

A blank music disc used on the box takes down its music; a written
one puts its music into the box in place of what it held. The box is
made four at a time on the engineering bench from steel or silver
ingots, note blocks and a circuit board; discs four at a time on the
crafting table from black wool, redstone and a steel ingot.

## Display

Run off a tension coil, a turn of charge lasting 120 ticks, it gives
off light 15. While it runs and the space five blocks wide across its
face and three high above it is clear, it holds up a screen filling
that space, facing the way it does: a pane tinted argon blue or the
colour of a dye, ruled with a faint grid and edged with a bright line,
showing white text in up to twelve lines. Text running to more lines
scrolls up one line every 45 ticks, starting over once it has all gone
by.

A written book used on it gives it the book's pages as its text, run
on one after another with a space between where a page does not end in
one, up to 32768 characters; a dye tints its screen and glowstone dust
turns it back to argon blue. Neither the book nor the dye nor the dust
is used up. Otherwise it opens on its coil. It is placed facing its
placer. Made on the engineering bench from steel ingots, silicon, a
circuit board and a base panel.

## Projector

Driven from behind, it needs 512 W. It throws the picture in the first
of its 24 slots the way its placer faced, onto the first block that is
not air up to 13 blocks ahead. That block must be the middle of the
bottom row of a wall of whole blocks seven wide and five high, with air
all across the front of the wall. The picture covers the wall's face,
and faint beams run to its corners from the lens. It looks at the wall
once a second; its comparator output is 15 while it has no such wall,
and 0 while it has one.

Slides bear one of 24 pictures. An eye of ender in the first slot shows
a hidden picture, and a clock a dial with the time of day, the hour
hand going round twice a day from 6 in the morning; with nothing there,
it shows colour bars. Its slots take only slides, eyes of ender and
clocks. A redstone pulse moves every slide up a slot, the first going
to the last.

Slides are crafted four at a time from eight paper round a glass pane.
A slide crafted with a dye comes out bearing the picture a set number
of places on, the number different for each dye. Made on the
engineering bench from steel ingots, glass, a circuit board, glowstone
and base panels.

## Player detector

Driven from below. It watches the cube reaching its range out from
itself on every axis: one block for every 128 W, no more than 64, and
no more than the range typed into its screen (64 when placed). A player
there, spectators aside, must stay for its reaction time before it
answers: 100 ticks less one for every 32 rad/s, never under 1. Then it
gives a full redstone signal on every side until no player is left.
With no power it sees nobody. Made on the engineering bench from lapis
lazuli, a radar unit, obsidian, a gold ingot and a base panel.

## Mob radar

Driven from below, needing 8 kW. It reaches 8 blocks out on each side
at that, and a block further for every 1024 W past it, up to 256, over
the whole height of the world. Its screen maps that square from above
with the radar at the middle: a mark for every mob and player there,
spectators aside, red for monsters, blue for players and green for the
rest, each naming the creature and its distance when pointed at. The
map shows what the viewer's client knows of, as the original did. Made
on the engineering bench from a radar unit, an LCD screen, a 2:1 steel
gear unit, base panels and a circuit board.

## Ground-penetrating radar

Driven from any side, it needs 32768 W. Its screen shows a slice of the
ground under it, from the block below it down 96 blocks, two pixels a
block, looked at afresh every second. The slice reaches 2·⌊log2(P −
32768)⌋ blocks out on either side, P being its power, and no more than
40; it reaches none out at 32769 W or less. It runs across the way its
placer faced, and the screwdriver swings it a quarter turn. Buttons
move it a block at a time either way across its face, no more than 512
blocks off, or back under the radar.

Ores show in a colour for each kind, spawners in orange, air in black
and other blocks in their map colours. Made on the engineering bench
from steel ingots, an LCD screen, base panels, a circuit board and a
radar unit.

## Cave scanner

Driven from any side, it needs 131072 W. In the cube reaching 16 blocks
out on every side of the point it scans, it marks each block that is
not air and has air beside it on a face, edge or corner: the walls of
caves, and the surface of the ground. Each mark is a small dot
coloured by its height, the hue running round once every 64 blocks;
the dots and the edges of the cube are drawn through the ground, and
can be seen from 256 blocks away. The client looks again every 4
ticks.

The scan starts on the scanner. Each use moves it four blocks the way
the user looks, up and down included, or four back when sneaking, and
tells the user where it now is. Made on the engineering bench from
steel ingots, base panels, a circuit board and a sonar unit.

## Cameras and screen

The CCTV camera and the spy camera each run off a tension coil, a turn
of charge lasting 120 ticks, and hold three dyes whose colours, in
order, make up the camera's code. A camera with no charge left is off.

The screen, driven from below, needs 4 N·m, 1 rad/s and 1024 W, and
holds three dyes of its own. Used sneaking, it calls up the nearest
camera within 64 blocks on every axis whose code matches its dyes, if
that camera is on. Used otherwise, it opens on its dyes. Its comparator
output is 15 while no camera within reach matches, and 0 while one
does; it looks once a second.

Called up, the spy camera opens a map of the ground below it, 24
blocks out on every side: the highest block in each column below the
camera in its map colour, darker the further below the camera it lies,
and the creatures in that square, from the camera's height down,
marked as monsters, players or others. The map stays open while the
player stands by the screen and the camera runs.

Called up, the CCTV camera shows the player the world from its lens,
holding them where they stand, until they sneak again, are pushed off
the spot or hurt, or the camera runs down or is broken. It is placed looking the way its placer faced; the
screwdriver turns it 5° to the left, or when sneaking tilts it 5° up,
swinging round from 60° up to 60° down, and says where it now points.

Made on the engineering bench: the screen from steel ingots, an LCD
screen, a circuit board and base panels; the CCTV camera from a gold
ingot, a glass pane, redstone, a steel ingot and a base panel; the spy
camera from steel ingots, a circuit board, base panels, redstone and a
glass pane.

## Landmine

A full block meant to be buried flush with the ground, run off a
tension coil (a turn of charge lasting 360 ticks). It is armed only
while its coil has charge, and then goes off when:

- a creature stands in the two blocks over it, feet down and not
  crouching (spectators aside);
- an arrow comes within a block of it;
- it fails of age: one tick in 20, a chance of one in one more than
  the charge left, never on a fully wound coil;
- it is opened: two chances in as many as the charge left.

Four slots take a gunpowder each, adding a blast as strong as half a
block of TNT, so 2 to 8; with none it only pops. Everything within 2
blocks takes four times the blast strength in damage, is blinded for
400 ticks and made sick for 450, and a creeper there blows up besides
at strength 3. With all four gunpowder it also tears out each block
touching it and every block of the same kind joined to it within 4
blocks, dropping them, and throws five rings of lit TNT.

Four more slots take modifiers: blaze powder makes the blast set
fires; a spider eye poisons those within 2 blocks for 200 ticks; TNT
throws a ring of twelve lit TNT within 5 blocks, on fuses of 5 to 14
ticks; glass sprays shrapnel at everything within 8 blocks, 8 damage
under 4 blocks off, 6 under 8, 4 past that. The mine and all it holds
are spent in the blast. Made on the engineering bench from a stone
pressure plate, redstone, a gold ingot, steel ingots and an igniter.

## Air gun

Faces one of the four sides and is driven from behind, needing 512 Nm
and 16 kW. It fires every 16 ticks less one for each doubling of speed,
no faster than every 4, down a lane one block across in front of it
reaching 10 blocks and 2 more for each doubling of torque. Each living
thing in the lane with a block under its feet is thrown along it at a
quarter of the doublings of torque in blocks a tick, and up at half a
block a tick, with the sound of a blast; whoever placed the gun never
is. Made on the engineering bench from steel ingots, base panels, an
impeller and a sonar unit.

## Protection domes

The force field and the containment field are spheres of force about
the block, driven from below and set by typing a radius, 128 at most
and 128 at first. Past its least power a field reaches 2 blocks and
one more for each step of power over that, no farther than 128 or
than the radius set. Anything above the block that stops light, as
high as the radius set, keeps the field down altogether. While up, a
field throws four sparks a tick from the block and shows as a faint
shell, blue for force and purple for containment.

### Force field

Needs 512 kW; each step is 32 kW. Arrows anywhere inside lose their
way and drop. At the rim, the outer three blocks of the sphere:

- a wither skull bursts at strength 1, sparing blocks;
- a fireball from a ghast or a player bursts at strength 2; one from
  a blaze fizzles out in flame; any other is put out;
- a thrown potion splashes there as if it had struck;
- a snowball or an egg breaks, one egg in 8 still hatching a chick,
  four of them one time in 32;
- lit TNT bursts at strength 4;
- a railgun round strikes there, as if it had met a block, though an
  explosive shell flies on;
- monsters are turned outward at a tenth of a block a tick, wandering
  off at an angle, and angry wolves are drawn inward at a fifteenth;
- any player but its placer within a block and a half of the edge is
  thrown out at a block a tick.

Each level of Protection on it reaches 8 blocks further.

Made on the engineering bench from lapis lazuli, a nether star,
diamonds, base panels and a gold ingot.

### Containment field

Needs 128 kW; each step is 8 kW. Monsters inside are kept from
despawning, and any within half a block of the edge is drawn back in
at half a block a tick. With 2 MW the ender dragon is held as well,
and with 512 kW the wither, each pulled in at a block a tick from 2
blocks short of the edge; a held wither forgets a target outside the
field. Made like the force field with purple dye for the lapis.

## Arrow gun

Faces one of the four sides and is driven from behind, needing 1 kW.
It holds 27 stacks of arrows, which hoppers can fill but not empty,
and gives a comparator their fill. It fires on the air gun's timing:
every 16 ticks less one for each doubling of speed, no faster than
every 4. Its lane is the air gun's, 10 blocks and 2 more for each
doubling of torque, cut short at the first block in the way; when
anything lives there it shoots one arrow from the block in front, a
little below its top, straight along the lane at a block a tick for
each doubling of torque and half a block more for each level of Power
on it. With Infinity on it, it keeps its arrows. Its arrows cannot be
picked up. Made on the
engineering bench from steel ingots, base panels and a dispenser.

## Launch cannons

Both are driven from any side at once, the torques of shafts turning
at the same speed adding up, and need 64 kW. They hold 11 stacks,
which hoppers can fill but not empty, and every 10 ticks fire the
first round they can from the middle of the block above them. The
aim is typed in: an azimuth in degrees round from east toward south,
an elevation up from level, and a speed in metres a second, which the
cannon holds to what its drive allows. Made on the engineering bench
from a steel ingot, circuit boards, base panels, a compressor and a
chest.

### TNT cannon

Fires TNT only, and gives a comparator full strength once it has none.
Its speed goes up to the square root of its power over 67.5, and its
elevation up to twice the angle whose sine is its torque over 32768
Nm, rounded up, or straight up past that. The fuse is typed in ticks,
5 at the least. Switched with the screwdriver, sneaking, or from its
screen to aim at a point, it takes the point's coordinates instead and
works out the rest each time it fires: from 11 m/s up, the slowest
speed whose steeper arc reaches the point, against a gravity fitted to
how TNT flies (8.4695 times the distance across to the power 0.2701,
times 0.8951 times the height to the power 0.0601 when the point is
higher). It then fires with a 50 tick fuse, and only at points no
further across than its top speed carries at 45 degrees; while it
waits, TNT within 256 blocks still in the air keeps its sideways speed
and TNT on the ground stops sliding. The recipe adds a block of
redstone.

The target designator, used, makes the block its holder looks at, up
to 512 blocks off and fluids included, the point of every TNT cannon
aiming at a point within 16 blocks of the holder on each axis, and
tells in the action bar the point and how many cannons took it. It is
crafted from an ender pearl over redstone between steel ingots, over
lapis between steel ingots.

### Block cannon

Any speed up to 1000 m/s and any elevation, once powered. It fires
blocks as falling blocks, and buckets of fluid as the fluid, handing
the empty bucket to a container on one of its sides or dropping it on
top. A block goes only if the torque covers it: a quarter of the
speed times the block's density, water being 1, rounded up to a
power of two; heavier blocks wait in their slots. It needs the space
above it clear.

## Heat ray

Faces any of the six ways, placed looking along its beam, and is
driven from behind; the screwdriver turns it. With 2 MW it throws a
beam 8 blocks out from its front, a block further for each 256 W
more, to 128. Anything but dropped items standing in the beam burns
for 2 seconds and 16 more for each 2 MW. Flammable blocks it crosses
catch fire on their open sides, and it works on others in turn:

- grass, ferns, flowers, mushrooms, crops, dead bushes, vines, lily
  pads, cobwebs, snow layers and water burn away;
- leaves and logs catch fire;
- stone, cobblestone, sandstone and stone bricks melt to lava, ice and
  snow blocks to water;
- gravel and mossy cobblestone bake to cobblestone, grass blocks and
  mycelium to dirt, dirt, podzol and farmland to sand, sand to glass;
- TNT is lit, and netherrack blows apart in a blast of 5 that sets
  fires.

Each change waits 4 ticks for each block it lies down the beam,
divided by the power in steps of 2 MW and by 2 for melting stone or 8
for thawing and burning away; TNT and fire need no wait, netherrack 6
ticks. The wait counts from the last change anywhere on the beam, and
a block still heating holds the beam back, as does one just baked or
blown apart. Full opaque blocks stop the beam. Made on the
engineering bench from obsidian, an emitter bulb, a lens, a barrel,
base panels and a power module.

## Turrets

A turret stands on a floor, or hangs from a ceiling when placed
against the underside of a block, and is driven through that block.
Powered, it looks over its range for the nearest monster, or player
it does not spare, that it can see from its head and can aim at: no
lower than 10 degrees below level standing, no higher than 10 above
hung. It swings its head toward a point a quarter of the way up the
mark, two degrees a tick round and one up or down. It spares its
placer, players in creative, and players let off; sneaking with the
screwdriver switches whether it shoots at players at all.

Players are let off with the cannon key, which belongs to the first
player to carry it. Anyone else who uses it on a turret placed by its
owner is let off by that turret and gives up the key; a key used on
someone else's turret, or by a player already spared, does nothing. Its owner using any key on their own turret sees
the players it spares, eight to a page, and lets one off the list by
clicking the name. The key is crafted from two steel ingots over a
base panel.

### Laser gun

Needs 8 MW. While powered its beam is always lit, out to 256 blocks
along wherever it points, whether or not it has a mark. Every living
thing within a block of the beam takes 4 damage a tick, as fire,
burns for 7 seconds and thaws if frozen. The first block the beam changes ends it for
that tick: sand turns to glass, stone, cobblestone, stone bricks and
sandstone melt to lava, grass blocks and mycelium bake to dirt, dirt,
podzol and farmland to sand, gravel to cobblestone, plants burn away,
other flammable blocks catch fire, and ice and snow thaw. Netherrack
blows apart in a blast of 3 that sets fires, TNT is lit, and full
opaque blocks stop it. Made on the engineering bench from an emitter
bulb, a lens, a barrel, a power module, a steel 2:1 gear unit and a
railgun's aiming unit and base.

### Gatling gun

Needs 64 kW at 1024 rad/s or more, and reaches 120 blocks; its aim
wanders up to 0.625 of a block either way off its mark. Ball bearings
go into the first slot of its 36-slot belt, by hand or from a hopper,
and every 4 ticks one stack moves a slot along toward the clip,
merging into the next where there is room. Whenever the clip is
empty it reloads for 4 seconds, which moves the whole belt on a slot
and its last stack into the clip. With a mark in range its barrels
spin up over 5 ticks, then it fires a round every tick along its
aim; one shot in ten uses up a bearing.

A round flies straight at a block and a half a tick and shatters
glass and ice within a block of it. It bursts when something living
comes within a block of it or it meets something solid, other than
a gatling gun, hurting every living thing within a block and a half
of it by 1, with no pause between hits, and nudging it away from the
gun. A slime takes an eighth of that, is thrown back a full block a
tick and keeps the round; when it dies it drops a tenth of the rounds
it took as ball bearings. Paintings, item frames and end crystals in
the burst are knocked down. Made on the engineering bench from two
cylinders, two steel gears and a railgun's aiming unit and base.

### Freeze gun

Needs 256 kW with at least 256 N·m, and reaches 64 blocks; it marks
only what is not frozen already. Its store takes snowballs, snow
blocks and ice from either hand or a hopper. While its mark is
within 5 degrees of its aim, a snow block in the store breaks down
into 4 snowballs and ice into 16, whenever they fit, and once a
second it fires a snowball straight at the mark at 3 blocks a tick.
The shot bursts where it strikes something living or solid, or after
4 seconds wherever it is, and freezes every living thing within 2
blocks of it for 50 minutes; creative players are let be, and water
puts the shot out. With neither snowballs nor ice in store it gives
a comparator 15. Made on the engineering bench from three steel
ingots, two blocks of ice, a steel 2:1 gear unit and a railgun's
base.

Frozen things cannot walk or jump, take no fall damage and do not
despawn. Milk does not thaw them; the laser gun's beam does.

### Anti-aircraft gun

Needs 64 kW with at least 1024 N·m, and reaches 128 blocks. It swings
twice as fast as the other turrets, four degrees a tick round and two
up or down, and marks only flying monsters off the ground and out of
water and lava: ghasts, phantoms, vexes, blazes, withers and the
ender dragon, when more than 2 blocks from it. Its store takes scrap.
With its mark within 5 degrees of its aim it fires flak straight at
it every 6 ticks, using a piece of scrap half the time. Flak flies at
6 blocks a tick and bursts where it strikes something living or
solid, or after 4 seconds wherever it is, dealing 2 damage to every
living thing within 4 blocks of the burst without pushing it; water
puts it out. Made on the engineering bench from three steel ingots,
two pipes, a compressor, a railgun's aiming unit and its base.

### Railgun

Needs 4 MW and reaches 164 blocks. Its 54-slot store takes railgun
rounds, classes 0 to 15, each twice the mass of the class before; a
class needs the square root of 512 times its mass in N·m, from 22 N·m
for class 0 to 4096 for class 15, and explosive shells, which need no
torque. Of the rounds in store it fires the heaviest class its torque
allows, or a shell if it allows none, once a second while its mark is
within 5 degrees of its aim, straight at the mark at 4 blocks a tick.

A shot pops like a small blast every tick of its flight, clears loose
blocks such as tall grass, snow and vines joined to its path within 4
blocks of it, and in water sets off a blast of strength 3 every tick
it is there. It strikes like the other turret shots, or after 4
seconds wherever it is. Every block within 3 blocks of the strike,
bar the far corners where the product of the three offsets reaches 9,
is hit:

- loose blocks break, and with them every block of the same kind
  joined to them within 5 blocks;
- from class 1 leaves, small flowers, sugar cane, lily pads,
  mushrooms, saplings, cobwebs, cacti and flower pots break the same
  way; from class 2 glass, glass panes, glowstone, mushroom blocks,
  ladders and signs; from class 3 logs, planks, wooden fences, wool,
  crafting tables, wooden doors and netherrack; from class 4 sand,
  gravel, clay and soul sand;
- from class 3 grass blocks turn to dirt, or break from class 5, and
  dirt breaks at its fourth hit, its third from class 8, second from 9
  and first from 10;
- from class 5 stone turns to cobblestone at its third hit, its
  second from class 10 and first from 11, and from class 13 breaks
  instead; cobblestone, mossy cobblestone and cobblestone walls break
  at their fourth hit, third from class 10, second from 11 and first
  from 12;
- class 14 breaks any block that can be broken, bar fluids and other
  railguns, with every block like it joined to it within 3 blocks, and
  class 15 within 6.

Hits are counted on each block until it breaks or something else
takes its place. Then every living thing within 6 blocks of the strike
loses its effects and, unless a player, drops what it holds and wears,
which cannot be picked up for 15 seconds; takes damage of 1 plus the
class plus 4 to the power of the class over 16384, rounded down, or is
killed outright by class 15; and is thrown along the shot's path at
the shot's speed times the class over 15. The ender dragon is hurt
through its head, as by a blast. End crystals, paintings and item
frames in reach take the damage too. Broken blocks drop as if mined.
The railgun is made on the engineering bench from a railgun's head,
aiming unit and base. Three class 0 rounds are made from three steel
ingots; eight rounds of each class after are made from one of the
class before with two, four or eight planks for classes 1 to 3, of
stone for 4 to 6, of iron ingots for 7 to 9, of gold ingots for 10 to
12 and of bedrock alloy ingots for 13 to 15.

An explosive shell flies as a round does, through water too, but
neither pops nor clears loose blocks. Where it strikes it bursts at
strength 8, setting fires, and does nothing else. Sixteen are made
from four steel ingots round ammonium nitrate.

### Flame turret

Needs 32 kW at 512 rad/s or more. Fuel lines and bedrock pipes fill
its 1000 mB tank with ethanol or jet fuel from any side. With fuel it
reaches 32 blocks, but leaves be anything nearer than 6, and holds its
aim 20 degrees above its mark. Once a second, with a mark and fuel, it
lobs a gob of burning fuel 20 degrees above its aim, using 1 mB, at a
quarter of the distance to the mark to the power 0.7, over 7, blocks a
tick, give or take an eighth; the gob falls 0.005 blocks a tick faster
every tick and flies through anything living. Where it meets a block,
or is inside one after its first 5 ticks, it sets fire to the air
there and beside it, and everything living within 1.5 blocks takes
fire damage and burns: ethanol deals 6 and burns for 4 seconds, its
fires dying down soonest, and jet fuel deals 9 and burns for 6. It
burns away after 12 seconds, and water puts it out. Made on the
engineering bench from three fuel lines, an igniter, a pipe, an
impeller, a steel shaft and a railgun's base.

### Sonic weapon

Takes power from every side at once, adding up the torque of all
sides turning at one speed; sides at different speeds give it none.
From 256 kW it sounds, once each tick, as loud as it is set to in its
screen, from 0 to 999 dB, but no louder than its torque allows. A
setting of n dB is 10 to the power n/10, and its torque allows
381469726 for each N·m; the smaller of the two, divided by a million,
is the intensity a block from its centre.

Everything living within 16 blocks on any axis takes that intensity
over the square of its distance from the centre, save players in
creative or wearing anything on their heads. From 1807500 it is
blinded for a second; from 2971000 it takes a point of drowning
damage one tick in 40; from 3906200 it is made nauseous for ten
seconds and slowed and its digging slowed for a second, animals
setting off for a spot up to 8 blocks away and monsters turning on
the nearest other monster within 10 blocks; from 100000000 it is
shaken apart, past armour and resistance. So 262144 N·m kills a block
away.

From an intensity of 400000 it also tries, once a tick for each of 6
blocks per 400000 up to 20, a random block that far around: an
infested block there is shaken back to its own block, with a
silverfish's death and five experience at the weapon. Made on the
engineering bench from four base panels, two sonar units and a
turbine.

### Van de Graaff generator

Driven from below, it gathers four times the square root of its power
in charge each tick, and reaches a block for every 1024 of charge, up
to 16. While it reaches anything, each tick it may spend all its
charge into a block beside it, never the one below: each metal block
weighs 50, water 20 and TNT 100 against 1 for none, other blocks and
other generators nothing. Metal blocks are the block tag
`torsion:conducts_discharges`, which holds the vanilla blocks of
metal and gem and the metal machines. TNT struck this way is lit.

If it spends nothing that way and holds any charge, it spends it all
into the nearest living thing it can see within reach of its dome,
never a player, for one damage more than its charge squared over
33554432, past armour; a full suit of chainmail carries it all off, a
full suit of leather half. A creeper so struck blows up where it
stands and dies. With nowhere to spend it, past 2097152 charge it
calls down lightning and blows up with a blast of 4 that starts
fires, and is lost. Rain falling on it halves its charge each tick.
Made on the engineering bench from two steel ingots, a rotor hub, two
glass panes, a drive belt and two base panels.

### EMP

A half-height block driven from below. Each tick it is given at least
268435456 W it stores that power as energy. Set down, it first takes
505 ticks to look through the 129 by 129 columns round it, 33 a tick,
throwing portal particles meanwhile; used with an empty hand after
that, it looks again, and shows how far charged it is.

Once it is done looking and has stored 83680000000 (twenty times
4.184 GJ), it goes off: every engine whose column lies within 64
blocks of it on both axes, in loaded chunks, is struck, save
hydrokinetic and wind engines. A struck engine gives no power, burns
nothing and sparks now and then until it is broken and set down
again. A flash grows from the EMP to 64 blocks over 20 ticks and goes
on for 10 more. The EMP is spent after, and neither stores nor goes
off again. Made on the engineering bench from four gold coils, a
diamond block, a bedrock shaft core, two base panels and a nether
star.
