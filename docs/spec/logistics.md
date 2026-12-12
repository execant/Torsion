# Item logistics

Machines that move items between inventories and the world.

## Sorting machine

Power comes in at its shaft face, set away from the player who placed
it, and it needs 1024 W. Each tick it takes items one at a time from
every stack in the inventory above it or, with no inventory there, from
the items lying on top of it. From each stack it takes one item a tick,
2 at twice its least power, 4 at four times, 16 at eight, 32 at twelve
and 64 at sixteen.

Its screen holds three rows of nine filters, one row for each side but
the shaft face: to the left of the shaft, opposite it and to its right,
marked on the block by red, green and blue bands. A filter is set by
clicking it with an item in hand and cleared by clicking it with an
empty hand; it holds no item, and one kind of item can be named by one
filter only. An item goes out of the side its filter names, or down
when none names it, into the inventory there if it has room and
otherwise thrown out that way.

Made on the engineering bench: a hopper between steel ingots over a
circuit board, on base panel legs.

## Item filter

Holds a template item, a buffer slot, and sixteen blacklist slots. It
takes power on any side, torques adding while they turn at one speed,
and needs 1024 W. Hoppers and pipes reach the buffer only: they can put
an item there while it is powered, matches the template and is not on
the blacklist, and can take from it at any time.

Four rules compare an item with the template, each set to match,
mismatch or ignore: the item itself, its data (the components that set
it apart from a plain item of its kind, compared whole), the mod that
adds it, and its tags. With the tag rule not ignored, each tag of the
template has a rule of its own, all starting at match, and the screen
pages through the first 32 of them. A blacklisted item is one equal to
a blacklist slot's item, data and all. A redstone signal turns the
answer over.

Made on the engineering bench: steel ingots around an LCD screen, three
circuit boards, and redstone between base panels.

## Item vacuum

A 54-slot store that takes power on any side, torques adding while they
turn at one speed, and needs 16 384 W. Every other tick, while powered:

- Loose items and experience orbs more than five ticks old, within its
  range in every direction, speed toward it: by the power over a
  megawatt, at least once, over the square of their distance, half as
  much upward, each part at most 0.125 blocks a tick, and 0.125 more
  upward when below it. Ones older than 50 ticks and more than 1.5
  blocks off spend 80 ticks of every 400 aiming at a point circling it,
  to work round what is in their way. The range is 8 blocks and one
  more for each 4096 W, up to 128.
- What has reached it, within a quarter block of it, goes inside while
  there is room once its pickup delay is over; orbs add to the
  experience it keeps.
- It empties the inventories at its four sides, other vacuums aside, a
  whole stack from each slot at four times its least power and one item
  otherwise.

Its screen shows the experience kept and has a button to let it out as
orbs beside it, as breaking it does. Hoppers reach every slot, and a
comparator reads how full it is.

Made on the engineering bench: an impeller in a ring of black wool,
steel ingots at the corners and a chest below.

## Item cannon

Nine slots and a breech turned from below, needing 128 N·m and 32 768 W.
Its screen takes the coordinates it aims at and steps through the
worlds, and shows whether an item cannon stands there. Every eight ticks
while powered and aimed at a loaded cannon, it takes the first stack it
holds and puts one item of it, or the whole stack at 524 288 W, straight
into the other cannon, firing only when some of it fits. Each shot
booms and throws a glimpse of the item toward the target that cannot be
picked up and is gone in a moment.

Hoppers put items in through any face and take them out from below.

Made on the engineering bench: a steel ingot, a double gear unit over
another between base panels, and a compressor and chest along the
bottom.

## Scalable chest

A steel chest turned from the face away from whoever placed it. It has
nine slots with no power, and from 4096 W one more for each 128 W past
that, up to 972; slots past the count keep what they hold but take
nothing more, from players or hoppers. Its screen shows 54 slots a page,
the closed ones greyed out, with buttons to turn the pages.

It opens only while powered, and not within a second of its power
cutting in or out. Each such change counts against it for a second:
past three it smokes and fizzes, past eight it bangs, and past ten it
bursts, throwing itself out as an item in a four-power blast.

Broken, its item keeps everything it held, and the chest placed from it
gets it all back. Hoppers reach every slot, and a comparator reads how
full it is.

Made on the engineering bench: a chest in a ring of steel ingots.

## Item refresher

A box taking power on any side, torques adding while they turn at one
speed, that needs 16 384 W. Every tick while powered it reaches 4 blocks
in every direction, and one more for each 1024 W past its least, up to
128. Loose items in reach that are within 20 ticks of despawning are
held there, and those lying on the ground hop up at 0.4 blocks a tick,
so the ones it keeps are seen to bounce.

Made on the engineering bench: an ender pearl in a ring of lapis lazuli,
steel ingots at the corners.

## Item pump

Blows items from the inventory behind it into the one in front,
driven on any of its other four sides together with at least 1024 W
at 256 rad/s; it moves one item a tick for each 1024 W, from as many
slots as that takes. Placed against an inventory it blows away from
it, and the screwdriver turns it.

Pumps in front of it carry the stream on whichever way they face, so a
line of pumps is a duct that only its first needs to drive. A line
that loops back on itself, or would blow into the first pump's own
source, does nothing. When the line ends in open air the items spray
out loose; any other block that holds no items stops it.

Eighteen filter slots hold no items: a click sets one to what the
cursor carries, or clears it. The list moves all but those items, or
switched over, only those. With tags on, items of one material in one
form count as the same, as deepslate iron ore does with iron ore
through c:ores/iron; with data on, damage, enchantments and other
item data must match too.

Made on the engineering bench, sixteen at a time: an impeller between
pipes, under and over three base panels each.
