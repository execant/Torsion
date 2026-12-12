# Transmission

Machines that store, split, switch and carry rotational power beyond the
shafts, gearboxes, bevel gears and clutch of power.md.

## Load

Power is not drained (power.md), but a block that stores energy needs to
know how hard the blocks it drives pull back. It walks the train from its
output: each block reached is asked for the torque it needs on the face the
walk arrived through, and answers 0 unless it reads power from that face.

- shafts, dynamometers, bevel gears, cross shafts and engaged clutches
  pass the walk on; a shaft driving into a portal passes it on past the
  matching portal block on the far side;
- a driving pulley passes it on out of its back when split and across the
  strap to the driven end's outputs, adding the answers;
- a selector clutch passes it on to its current output, a distribution
  clutch to every output carrying power, adding the answers;
- a splitter passes it on: when splitting, to both outputs, adding the
  answers; when merging, from either input to its output;
- a gearbox passes it on, dividing the answer by its ratio in torque mode
  and multiplying it in speed mode; a worm gearbox divides it by 64, a
  high-ratio gearbox divides or multiplies it by 256 as its mode says, a
  CVT by its current ratio;
- a bus controller passes it on to every output side of its bus, each
  answer multiplied by the side's ratio in speed mode and divided by it
  in torque mode, adding the answers;
- machines answer with their minimum torque;
- a flywheel answers for itself (below) and does not pass the walk on.

Each block is asked at most once per walk, so loops end. The total is
rounded up to a whole N·m.

## Sources

A block that merges power needs to know what feeds it. It walks the train
back from its inputs: each block reached on its output face adds what
feeds that face.

- an engine adds itself, and so do a spring accumulator and a coil winder
  while they let power out;
- a driven pulley follows the driving end's input across the strap, and a
  take-off pulley also its own input;
- a power bus block follows its controller's input from any side carrying
  power;
- a shaft fed through a portal follows the shaft driving into the portal
  on the near side;
- shafts, dynamometers, gearboxes, worm and high-ratio gearboxes, CVTs,
  bevel gears, cross shafts, engaged clutches, selector clutches and
  distribution clutches follow their input from any output carrying
  power;
- a splitting splitter follows its input from either output; a merging one
  follows both inputs from its output, and marks the walk if it has bedrock
  gears;
- a flywheel follows its input, and adds itself as a source when nothing
  upstream does and it is turning.

Each block is visited at most once. A walk that reaches the asker again is
a loop.

## Flywheel

A rotor of radius r = 0.75 m and thickness 0.25 m on a mount, horizontal,
input opposite its output. Its moment of inertia is I = m·r²/2 with
m = 0.25·π·r²·ρ.

| rotor            | ρ (kg/m³) | σ (Pa)     | max τ | min τ | max ω |
| ---------------- | --------- | ---------- | ----- | ----- | ----- |
| wood             | 800       | 20e6       | 16    | 4     | 2981  |
| stone            | 3000      | 0.9·100e6  | 128   | 32    | 3265  |
| iron             | 7800      | 5·400e6    | 512   | 128   | 9548  |
| gold             | 19300     | 120e6      | 4096  | 1024  | 1486  |
| tungsten         | 10100     | 8·980e6    | 8192  | 2048  | 16613 |
| depleted uranium | 19050     | 6·400e6    | 4096  | 1024  | 6692  |
| bedrock          | 13650     | none       | 2³¹−1 | 16384 | none  |

Min τ is max τ / 4 (bedrock: 16384). The rotor bursts above
max ω = √(2·100·σ/(ρ·r²)).

Every tick, with input (τ_in, ω_in), rotor speed ω and load L from the walk:

- τ_in ≥ min τ and L ≤ τ_in: if ω ≤ ω_in, ω grows by (τ_in − L)/I, capped
  at ω_in; otherwise it falls by (τ_in + L)/I. The output torque becomes
  min(τ_in, max τ).
- τ_in ≥ min τ and L > τ_in: ω falls by (L − τ_in)/I; the output torque
  keeps its last value.
- τ_in < min τ: ω falls by L/I, the output torque keeps its last value; with
  no load the rotor turns on indefinitely.

ω is an integer: a change of c < 1 per tick is applied as one step every
⌈1/c⌉ ticks, a larger change is truncated. At ω = 0 the output torque is 0.
The output is (torque, ω).

Asked for its load, a flywheel driven by a lighter rotor (earlier in the
table) answers its own max τ; otherwise it answers its torque plus its own
load while it is more than 5 % below its input speed, else just its load.

A comparator reads ⌊15·ω/max ω⌋. The rotor hums at pitch √(ω/1024), every
69/p − 3/p² ticks for pitch p.

### Bursting

Above max ω the rotor bursts: an explosion of power
min(12, ∛(E/(f·2.5e6))), at least 1, where E = I·ω²/2 and
f = 0.25·√ω·(ω/65536)^1.5, divided by 2.5 for stone and multiplied by 1.25
for stone and gold. The housing stays as an empty mount that carries
nothing and breaks into a machine mount.

### Making

A rotor is eight of its material around a steel gear on the crafting table:
planks, stone, iron, gold, spring tungsten, depleted uranium (only when
another mod provides it) or bedrock alloy. A flywheel is its rotor over a
machine mount on the engineering bench.

## Splitter

A steel housing with three faces in use: the in-line output (FACING), the
in-line input opposite it, and the branch (BEND) at a right angle to FACING,
on either side. The screwdriver turns it through its eight orientations
(each output with the branch on its right, then on its left) and, sneaking,
switches it between splitting and merging.

### Splitting

The in-line input's torque τ is shared between the in-line output and the
branch, both at the input speed. The share is chosen on the splitter's
screen:

| setting       | in line     | branch      |
| ------------- | ----------- | ----------- |
| 1:1           | ⌊τ/2⌋       | ⌊τ/2⌋       |
| n−1:1 in line | ⌊τ·(n−1)/n⌋ | ⌊τ/n⌋       |
| 1:n−1 branch  | ⌊τ/n⌋       | ⌊τ·(n−1)/n⌋ |

for n = 4, 8, 16, 32 (3:1 up to 31:1 either way).

### Merging

The in-line input and the branch are both inputs; the output is in line.

- Both inputs at 0: output 0.
- The sources walk finds a loop: the splitter fails.
- Both inputs carry torque and more than four engines feed them: the gears
  strain. Each tick throws a spark and a faint grinding sound and the output
  keeps its last value; after 20 such ticks in a row the splitter fails. A
  splitter with bedrock gears, or one fed through a merging splitter with
  bedrock gears, never strains.
- Equal speeds: torques add.
- One input at 0 rad/s: the other passes through.
- Different speeds: the gears fight, with a spark and grinding each tick;
  the output is a random speed in [0, max ω] and a random torque in
  [0, min τ].

A failed splitter explodes with power 4 without breaking blocks and carries
nothing until it is broken and placed again.

Right-clicking with a bedrock gear unit fits bedrock gears; the splitter
keeps them when broken.

### Making

Two splitters on the engineering bench from steel ingots, steel rods, a
steel gear and base panels:

    I S P
    S G P
    I S P

## Selector clutch

A steel housing that takes power on one horizontal face and passes it
unchanged out of one of the other five. Which one depends on the strongest
direct redstone signal it receives (0–15, as from a repeater, a lever on it
or dust leading into it; a redstone block beside it gives 0): its screen
sets a face for each of the sixteen levels, each button stepping through
down, up, north, south, west and east. A level never set sends power
straight through. A level set to the input face sends nothing.

The screwdriver turns the input face. The table holds absolute faces, so a
turned clutch keeps sending power the same ways.

### Making

On the engineering bench from base panels, steel rods, a steel 2:1 gear
unit and redstone:

    P S P
    S G S
    R S R

## Distribution clutch

A steel housing with an input on one horizontal face, an in-line output
opposite and two side outputs. Every output turns at the input speed.

Each tick the side outputs, taken in the order north, south, west, east,
each receive the smaller of their requested torque and what is left of the
input torque. The in-line output receives whatever remains. An output that
is switched off, or receives no torque, carries nothing.

Outputs are switched in one of two modes, changed on the screen or by
sneaking with the screwdriver:

- screen: each side output has a switch and a requested torque; the in-line
  output is always on;
- redstone: the strongest direct redstone signal switches the outputs by
  its bits, 1 north, 2 east, 4 south, 8 west, the in-line output included.

The screen also shows the input torque and speed.

### Making

On the engineering bench from steel ingots, a steel gear, steel rods, a
steel 2:1 gear unit, base panels and a circuit board:

    s g s
    S G S
    P r P

## Worm gearbox

A steel housing with the input on one horizontal face and the output
opposite. It multiplies torque by 64 and divides speed by 64, losing speed
to friction:

    ω_out = ⌊⌊ω_in/64⌋ · (128 − 4·log₂ω_in)/100⌋,   τ_out = 64·τ_in

Below 128 rad/s the factor is slightly above 1; at 65536 rad/s it is 0.64.
A torque past the limit (power.md) is held at the limit, with a spark and
a faint grinding sound each tick. It takes no lubricant and does not wear.

### Making

On the engineering bench from steel rods, a worm gear, a steel gear and a
machine mount:

    S W .
    . G S
    . M .

## High-ratio gearbox

A bedrock-geared housing with the input on one horizontal face and the
output opposite, at a fixed ratio of 256. In torque mode it multiplies
torque by 256 and divides speed by 256; in speed mode the reverse.
Sneaking with the screwdriver switches the mode. Past the limit the output
is held at the limit, with a spark and grinding each tick.

It turns only while it holds lubricant (up to 20 000 mB, a bucket at a
time). On four ticks in every eight while its output turns it draws
⌊f · log₂ max(ω_out, τ_out)⌋ mB, with f = 0.25 on peaceful and easy, 1 on
normal and 2.5 on hard. It keeps its lubricant when broken, and a
comparator reads ⌊15 · lubricant / 20 000⌋.

### Making

On the engineering bench from bedrock rods, bedrock 16:1 gear units,
tungsten bearings and a machine mount:

    S G S
    S G S
    B M B

## CVT

A housing with the input on one horizontal face and the output opposite,
whose ratio r is changed while it runs. r > 0 multiplies speed by r and
divides torque by r; r < 0 multiplies torque by |r| and divides speed by
|r|; 1 and −1 pass power unchanged. Past the limit the output is held at
the limit, with a spark and grinding each tick.

It has 32 slots for drive belts, one belt each. The first 31 set the widest
ratio: with n belts in a row from the first slot, |r| is at most the
largest power of two not above n + 1 (1 belt: 2, 3: 4, 7: 8, 15: 16,
31: 32). The last slot must hold a belt, and the CVT must hold lubricant
(up to 20 000 mB, a bucket at a time, never used up), or it carries
nothing. Belts drop when it is broken.

Its screen switches between three modes:

- manual: |r| is typed in and a button picks speed or torque;
- redstone: one ratio while unpowered and another while powered, each
  stepped through 1, 2, 4, 8, 16 and 32 for speed, then torque, skipping
  those the belts do not allow;
- automatic: a target torque is typed in, and each tick r becomes
  - 1 when the input torque τ is at least the target and under twice it;
  - when τ is larger, the largest n with ⌊τ/n⌋ at least the target, up
    to the widest ratio, as a speed ratio;
  - otherwise the smallest n with n·τ at least the target, up to the
    widest ratio, as a torque ratio.

A ratio above the belts' limit is cut to the limit, keeping its sign.

### Making

On the engineering bench from diamond bearings, bedrock rods, a circuit
board, a machine mount and an LCD screen:

    B S B
    B S B
    s M c

## Spring accumulator

A housing that winds a spring with the power fed into its input face and
lets it out of the opposite face. It comes in steel and bedrock.

Energy is counted as the sum of the power fed in each tick, so 20 units
make a joule; E below is that sum and J = ⌊E/20⌋.

While not powered by redstone it carries nothing out and, when its input
has torque τ and power P = τ·ω with

    τ ≥ τ_min = max(1, ⌈2^⌈log₂(⌊log₂ J⌋³)⌉⌉ / 2)
    P ≥ P_min = 2^⌈log₂(⌊log₂ J⌋⁴)⌉

(both 1 while J is 0), adds P to E. A bedrock spring also needs at least
16 N·m, or 16·2^⌈log₂(⌊log₂ ⌊E/80⌋⌋³)⌉/2 when that is more. A tighter
spring therefore takes ever more torque to wind further.

While powered it lets out the release torque and speed set on its screen,
each at most 1024 (bedrock 4096), the torque also at most √J/4 rounded up
to a power of two or one and a half times one. Each tick it loses τ·ω
from E, and stops at 0. It counts as an engine to the sources walk.

Past 720 MJ (bedrock 240 TJ) the spring lets go: the block is removed and
three explosions of power 8 go off within a block of it (bedrock:
twenty-four within nine blocks), then one of power 8 (bedrock 12) at its
centre.

It keeps its energy when broken, and a comparator reads ⌊15·J/capacity⌋.

### Making

On the engineering bench from a brake, a tension coil, a steel shaft core
and a machine mount; the bedrock one takes a bedrock coil and a bedrock
shaft core:

    B C S
    . M .

## Pulleys

Pulleys carry power across a gap on a strap: the pulley on drive belt,
the sprocket on drive chain, the take-off pulley on drive belt. Each has
an axle face, and is either driving (the default) or driven; the
screwdriver turns the axle face through all six, then through the six
again with the split flag set (take-off pulleys have no flag), and with
sneak switches between driving and driven. A placed pulley's axle goes
into the block it was placed against.

### Linking

A strap is used on one pulley, which it remembers, then on a second. The
two link when one drives and the other is driven, their axles are
parallel, they lie in a straight line across those axles, and every block
between them can be replaced (air, plants, fluids). Linking takes one
strap per block between them, none in creative. A pulley already linked
cannot be linked again; breaking either end drops the straps, up to a
stack, and frees the other end. The link carries power only while all of
the above still holds.

### Pulley and sprocket

The driving end reads its axle face. Unsplit, it gives nothing out of
its own faces and puts all of its input on the strap; split, it gives
⌊τ/2⌋ out of the face opposite the axle and puts the rest on the strap.

The driven end gives out of its axle face, and when split out of the
opposite face too, the strap's power with

    τ = min(τ_strap, T)          halved when split
    ω = ω_strap                  while ω_strap ≤ S
    ω = ⌊S + √(ω_strap − S)⌋     past S

where T and S are 8192 and 8192 for a belt, 16384 and 65536 for a chain,
each a quarter while the strap is wet. A dry chain driven so that ω
comes out above 65536 flies apart: the driven sprocket is removed and an
explosion of power 2 goes off there.

### Take-off pulley

Both ends sit in a shaft line, reading the axle face and giving out of
the opposite one. While linked, the driving end passes on τ − 64 (wet
τ − 16), at least 0, at its input speed; unlinked, all of it. The driven
end merges what it reads in line with what the strap brings,
min(τ_strap, 64) (wet 16) at the strap speed (wet, times a random 0.75
to 1, then slipping from 2048 as above): torques add, and the speed is
the mean of the two, even when one of them is still.

### Weather and coasting

Each tick in the rain, with sky above, a pulley has a 1 in 900 chance to
be soaked for 3 more minutes, 15 at most. It dries only while turning:
the driving end while its input carries power, the driven end while its
output does.

A driven end whose link is broken keeps its torque and loses 2 % of its
speed each tick, rounded down, until it stops.

### Making

On the engineering bench, two at a time; the sprocket takes a steel gear
where the pulley takes a steel shaft core:

    s P s           . B .
    . H .           S g S
    s P s           . B .

with steel ingots, base panels and the hub for the pulley and sprocket;
two pulleys, two steel shafts and a steel gear for the take-off pulley.

## Tension coils and the coil winder

A tension coil stores turns, 0 to 32 000, and stacks to one. The plain
coil has stiffness 1 and drive scale 1; the bedrock coil 16 and 4. It
shows its turns as a bar and in its tooltip.

The coil winder holds one coil and has a shaft face; its screen switches
it between winding and unwinding.

Winding, it reads the shaft face, gives nothing, and while the speed is
above 0 counts ticks. Once the count reaches

    ⌊log₂ n⌋ / ⌊log₂(ω + 1)⌋      (0 while n < 2)

for a coil at n turns, the count restarts and, if n is below
min(⌊τ / stiffness⌋, 32 000), the coil gains a turn. A plain coil then
snaps with chance n/65 536 times 0.01 (peaceful, easy), 0.05 (normal) or
0.15 (hard), and is gone.

Unwinding, it reads nothing and, while the coil has turns, gives
8·scale N·m at 1024·scale rad/s out of its shaft face, losing a turn
every 20·stiffness ticks. It counts as an engine to the sources walk. The
coil drops when the winder is broken.

### Making

The tension coil from four steel ingots on a crafting table:

    . s .
    s . s
    . s .

The coil winder on the engineering bench from steel ingots, a steel
shaft, a steel gear unit and base panels:

    . s s
    . h g
    p p p

## Dynamometer

A shaft section in a housing, placed and turned like a shaft, that
passes its input on unchanged and shows the torque, speed and power on
the four faces around the shaft. A comparator reads 0 without power,
otherwise ⌊15·P / 2²⁰⌋ held between 1 and 15.

### Making

On the engineering bench, two at a time, from a steel shaft, an ender
pearl, a machine mount and an LCD screen:

    . S .
    . E .
    . M s

Silicon in place of the ender pearl makes four.

## Power bus

A bus controller takes power in through one horizontal face and shares
it over the power bus blocks joined to it. Every 10 ticks it finds them:
the bus blocks beside its four horizontal faces, then every bus block
touching one already found, on any face, up to 4096. Each block joins
through the face it was found from, its input side; a block already
driven by another controller stays with that one.

Each bus block has a slot on each horizontal face for one gear unit
(2, 4, 8 or 16, of any material), set into it from the screen or by
using the gear unit on that face, and a switch per face between gearing
up speed and gearing up torque. A face is an output side when it holds a
gear unit, is not the input side, and does not face a bus block, a
controller, or a clutch that is disengaged. With n output sides over the
whole bus and the controller's input τ, ω, each output side gives

    τ' = ⌊τ / n⌋, then ⌊τ'/r⌋ at ω·r (speed) or τ'·r at ⌊ω/r⌋ (torque)

for its ratio r, or nothing when either comes out 0. A gear unit whose
material would fail at that torque or speed (power.md) breaks, but only
while a block with a block entity sits against that face.

The controller holds up to 8000 mB of lubricant, a bucket at a time, and
gives nothing without it. Every 100 ticks, while it has power, it uses
max(1, ⌊2·u·b + n⌋) mB, where b is the number of bus blocks and u is 0.25
(peaceful, easy), 1 (normal) or 2.5 (hard). Used with an empty hand it
reports its input, the output sides, the bus blocks and its lubricant.

### Making

On the engineering bench from steel ingots and steel bearings around a
drive belt (four bus blocks) or a circuit board (a controller):

    S M S
    M C M
    S M S

## Shafts through portals

A shaft whose output faces a nether portal block or an end portal block
drives across it. A nether portal leads between the overworld and the
nether, an end portal between the overworld and the end, as the portal
itself sends travellers. The far portal block keeps the height and
carries x and z by the ratio of the two dimensions' coordinate scales,
rounded down: an eighth going into the nether, eight times coming out,
unchanged to and from the end. It must be a portal block of the same
kind that leads back. The shaft past it, continuing in the same
direction, takes the near shaft's output as its input when it reads
from that portal block and has not failed; nothing else takes power from
a portal.

A shaft driving into a portal keeps its own chunk loaded, and so does a
shaft fed through one, for as long as it is fed. The far chunk must be
loaded, by a player or by its own shaft, for the link to start. Breaking
a shaft releases its chunk; a chunk held by a shaft that is gone is
released when the level loads.

