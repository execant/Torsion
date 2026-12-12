# Materials, crafting and wear

## Ambient temperature

Machines that care about heat compare themselves with the ambient
temperature of their position, in °C:

    T_amb = round(30·t) + 40 if the dimension is ultrawarm

where t is the biome temperature at the block (plains 0.8 → 24 °C, desert
2.0 → 60 °C, snowy plains 0.0 → 0 °C). The Nether therefore sits at 100 °C.

## Crafting parts

Ordinary parts are made on the crafting table. Machines are made only on the
engineering bench.

Per material (wood, stone, steel, tungsten, diamond, bedrock) there is a rod,
a gear, gear units of 2:1, 4:1, 8:1 and 16:1, a bearing and a shaft core. The
wood rod is the vanilla stick, and wood has no bearing. The base item of a
material is planks, stone, a steel ingot, a spring tungsten ingot, a diamond
or a bedrock ingot.

| part            | recipe                                                     |
| --------------- | ---------------------------------------------------------- |
| rod             | three base items on a diagonal; 2 stone, 3 steel/tungsten/diamond |
| gear            | plus of five base items; 1 wood, 2 stone, 3 steel, 5 tungsten |
| 2:1 unit        | two gears and two rods, crossed                            |
| 4:1 unit        | two 2:1 units and two rods                                 |
| 8:1 unit        | a 4:1 and a 2:1 unit and two rods                          |
| 16:1 unit       | an 8:1 and a 2:1 unit, or two 4:1 units, and two rods      |
| bearing         | eight ball bearings around the material's core item        |
| shaft core      | base item between two rods on a diagonal                   |

A gear unit splits back into two of the next smaller unit (16:1 into two
4:1). The diamond gear (four diamonds around a tungsten gear, six made), the
bedrock rod (four bedrock dust around a steel rod, four made), the bedrock
gear (bedrock dust and steel ingots, eight made) and the bedrock bearing
(bedrock dust around a steel bearing) are made in the foundry.

Other parts: base panel (three steel ingots, three made), machine mount, ball
bearings (one steel ingot gives four, four give sixteen), worm gear, and the
engine, boring and miscellaneous parts each machine recipe needs. Their
recipes are in `src/main/resources/data/torsion/recipe/`.

Storage blocks hold nine of steel, coke, anthracite, lonsdaleite and bedrock
ingots. Blast shielding (four from obsidian and steel) resists explosions.

Iron scrap comes from iron bars, rails or a bucket and smelts back to iron.

The dusts and by-products make everyday things on the crafting table:
silver iodide from salt and a silver ingot; four ammonium nitrate from
gunpowder, redstone, salt and coal dust; two red gold dust from redstone
and gold ore flakes; two TNT from four ammonium nitrate, four sugar and
sand; eight paper from a water bucket over three sawdust over three
stone; dirt from sand and compost; eight torches from coke over a stick;
bedrock from eight bedrock dust around stone; and a diamond back from a
diamond shaft core. Four sawdust in a square make an oak log, or with a
black, white, red, orange or brown dye beside them a spruce, birch,
jungle, acacia or dark oak log; as in the original, a ground log gives
more logs back than it was. Flour bakes into bread.

## Foundry

A block with a 3×3 work grid, three additive slots, three output slots and a
temperature. It needs no shaft power.

### Temperature

Once a second the foundry moves its temperature T one degree toward a target,
two when T is less than half or more than twice the target. The target is the
ambient temperature, halved next to water and quartered next to ice (which
melts), plus 200 (100 when ambient is already 100 or more) for adjacent fire
and plus 600 (400) for adjacent lava. T never exceeds 2000 °C. Above 100 °C
adjacent snow vanishes and ice melts. Heaters (M5) add temperature directly.

### Processing

A process is chosen from the grid and the additives; it runs while T meets
its temperature and its products fit. One process takes
2·⌊(1500 − (T − 600))/12⌋ ticks, at least one: 250 ticks at 600 °C, falling
as T rises. Progress drops to zero only when no process is possible.

Alloying: every filled grid slot must hold the main item, and each counts
once. The output count is the number of main items, divided by the
per-output requirement when it has one; scrap needs exactly nine and the
bedrock alloy exactly one steel ingot. An additive slot the recipe does not
name must be empty. Each additive item the recipe asks for is consumed per
process with probability clamp(p·n, p, 1), where p is the additive's rate and
n the count produced; every grid slot loses one item. The iron block recipe
needs empty output slots and gives, per block, 2 steel ingots, 3 charcoal
and 5 iron ingots.

| main item          | additives (rate)                                  | T    | output            |
| ------------------ | ------------------------------------------------- | ---- | ----------------- |
| iron ingot         | coal (100%), gunpowder (3.6%), sand (0.2%)        | 600  | steel ingot       |
| iron ingot         | charcoal (100%), gunpowder (3.2%), sand (0.2%)    | 600  | steel ingot       |
| iron ingot         | coke (100%), gunpowder (1.8%), sand (0.1%)        | 600  | steel ingot, bonus up to ×2 |
| iron block         | coke (100%), gunpowder (16.2%), sand (0.9%)       | 600  | 2 steel, 3 charcoal, 5 iron each |
| 9 scrap            | none                                              | 600  | steel ingot       |
| coal               | none                                              | 400  | coke              |
| sand               | aluminium powder (25%), blaze powder (2.5%)       | 700  | silicon dust, bonus up to ×1.8 |
| steel ingot        | coke (75%), redstone (40%)                        | 1000 | spring steel ingot |
| aluminium ingot    | silicon dust (20%)                                | 900  | silumin           |
| spring steel ingot | tungsten flakes (5%), obsidian (20%)              | 1100 | spring tungsten ingot |
| steel ingot        | 4 bedrock dust (100%) per ingot                   | 1450 | bedrock ingot     |

Bonus: with probability 1.005^(n²) − 1 the output is multiplied by
1 + u·b, u uniform in [0, 1) and b the bonus. Steel gives 0.6 experience per
ingot, stored until a player takes a product or the foundry is broken.

Automation takes products from any face. A stack offered to the grid joins
only slots that already hold that item; otherwise it goes to a slot where
some alloying recipe uses it. Each grid and additive slot can be locked
against automation, and a "keep last" switch stops processes that would empty
a grid slot. A comparator reads 15 while nothing can be made, else 0.

A crafting pattern in foundry mode (see gear.md) goes in the slot under
the arrow. While one is there, automation puts into each grid slot only
the item the pattern shows there, and no more than the pattern's input
limit; slots it leaves empty take nothing, and the grid locks give way
to it. Additives are routed as before.

Shaped forging: a 3×3 pattern in the grid (no additives) made at a
temperature, optionally progressing only every k-th tick. Used for the diamond
gear (1400 °C), the high-temperature combustor (1100 °C) and the bedrock parts
(1000 °C).

## Engineering bench

A crafting block for machines, with a 3×3 grid that keeps its items and a
3×3 output tray. It crafts every engineering recipe and every ordinary
crafting recipe, engineering recipes first; engineering recipes are not
available on the crafting table. Taking the shown result crafts once,
shift-taking crafts as many as fit; container items (bottles, buckets) stay
in the grid.

Recycling: steel parts placed alone are taken apart into scrap worth their
steel (nine scrap per ingot), in full stacks across the tray: base panel 9,
steel rod 9, steel gear 15, worm gear 33, 2:1 unit 48, 4:1 unit 114,
8:1 unit 180, 16:1 unit 244, mount 9, shaft core 15, nine ball bearings 4.

Disassembly: a machine alone in the centre, undamaged and unchanged, is
split back into its engineering recipe's ingredients, each landing in the
tray slot matching its place in the recipe; the centre must hold at least
as many machines as the recipe makes, and every target slot must have room.

Automation inserts into the grid from any side but the bottom and takes from
the tray through the bottom. A rising redstone edge crafts once into the
tray centre, or takes the grid apart when nothing can be crafted. With a
redstone upgrade (see power.md) it does the same every 6 ticks while its
grid holds anything and no signal comes in, with a click.

A crafting pattern in bench mode goes in the slot above the result.
While one is there, automation puts into each grid slot only the item
the pattern shows there, up to its input limit, and nothing into the
slots it leaves empty. Hands fill the grid freely either way.

## Gearbox wear

A gearbox has damage d (0–480 from lubricant starvation, no cap from heat).
Its output torque is multiplied by 0.99^d; the gauge reports
⌊100·(1 − 0.99^d)⌋ %.

### Lubricant

| material | needs lubricant | consumes it | capacity (mB) |
| -------- | --------------- | ----------- | ------------- |
| wood     | no              | no          | 0             |
| stone    | yes             | yes         | 8000          |
| steel    | yes             | yes         | 24000         |
| tungsten | yes             | yes         | 24000         |
| diamond  | yes             | no          | 1000          |
| bedrock  | no              | no          | 0             |

While a gearbox that needs lubricant turns (ω_in > 0):

- with an empty tank, after its first 100 ticks it gains one damage with
  probability 1/40 per tick, up to 480, and throws sparks when
  u₁·u₂ > 0.99^d;
- otherwise, if it consumes lubricant, every 80 ticks it uses
  max(1, ⌊r·log2(ω_in)/4·b⌋) mB, where r is 1 except stone,
  max(1, 1 + ω/8192), and tungsten, min(1, 0.5 + max(0, (log2 ω − 2)/32)),
  and b is the bearing factor.

A lubricant bucket adds 1000 mB if it fits. Sneak-using an empty bucket
discards the lubricant. A comparator reads ⌊15·lubricant/capacity⌋.

### Bearings

A stone, steel, tungsten or diamond gearbox takes a bearing of a material up
to two tiers above its own (and any lower one except wood). With a bearing k
tiers above, consumption is multiplied by max(0.1, 1 − k/4); k tiers below,
by 1 + k. A diamond or better bearing stops consumption; a bedrock bearing
also stops starvation damage. Fitting a bearing drops the previous one unless
it was the gearbox's own. Bedrock and wood gearboxes take none.

### Temperature

Once a second the gearbox temperature T moves: +1 while turning if the
gearbox heats (wood always, stone at ω ≥ 8192), then toward ambient by 1 (2
when stopped) from above or 3 from below. Above 90 °C wood and stone gain one
damage with probability 1/2. Above 120 °C a wood gearbox sets fire around it.

Cold: the effective temperature adds max(0, block light − 10) and, when
P ≥ 131072 W, log2(P/131072). At or below −20 °C a lubricated gearbox's
output speed is divided by 1.4^(−(T_eff + 20)/40); at or below −15 °C a wood
gearbox gains damage with probability min(1, (−T_eff − 15)/40) per tick.

### Repair

Using the gearbox's own gear on it removes 1 + 20·k damage, k uniform in
[0, 18 − ratio). The item form keeps damage, lubricant and bearing.

## Shaft repair

A failed shaft is mended with its material's rod (a stick for wood). Snapping
under torque may drop that rod.
