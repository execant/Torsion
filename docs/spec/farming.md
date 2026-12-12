# Farming

Crops and what Torsion's machines do with them.

## Canola

A crop of ten stages, 0 to 9, planted from canola seeds. It lives on
farmland that is not dry, in light of 6 or more or under open sky; when
either fails it breaks and drops one seed. It grows only in light of 9
or more and when the block above is not something solid that lets light
through, such as glass or a slab: on each random tick it then grows one
stage one time in three. Bone meal adds one to four stages.

Broken before it is grown, it drops one seed. Grown, it drops
(1 or 2) × (2 + 0 to 7 + 0 to 4) seeds, 2 to 26; with Fortune f it drops
at least 2f, and at least that count times a random fraction of
(1 + f).

Nine seeds craft into dense canola seeds and back. Used on moist
farmland, or on a block above it, dense seeds sow the three by three
blocks around that spot; a seed drops wherever one cannot be sown.

Seeds turn up in grass broken without shears one time in 40, in dungeon
chests (1 to 12, four times in ten) and in mineshaft chests (1 to 12,
one time in ten).

The grinder presses canola seeds into canola husks and lubricant (see
processing).

## Compost bin

An unpowered bin with slots for matter, yeast and compost. While its
temperature is between 40 and 70 °C and it has yeast, it rots one item
of matter a batch into compost: one for scraps (eggs, cookies, wheat,
canola seeds and husks), saplings, lily pads, small flowers and
mushrooms; two for sugar cane, leaves, grasses, ferns, vines, tall
flowers and vegetables, bread, apples and melon; three for fish, rotten
flesh and spider eyes; four for beef, pork and chicken. The values are
data (data map `torsion:compost`).

A batch is done when a count reaching 100 passes it; the count gains
1 + (T − 40) / 4 a tick. After a batch, a piece of yeast dies with a
chance of one in 75 − T.

Every second its temperature moves a degree toward its surroundings,
two when it is more than twice as hot or less than half as warm: the
biome's, 5 °C less beside water, 15 less beside ice, 50 more beside
fire and 200 more beside lava. Above 70 °C nothing rots.

Hoppers put matter and yeast in and take compost. Made on the
engineering bench: steel ingots in an arch over three base panels.
