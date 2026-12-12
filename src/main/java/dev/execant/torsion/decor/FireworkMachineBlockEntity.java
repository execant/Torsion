/*
 * Firework machine: driven from any side, it makes rockets of what it
 * holds and sends them up, one each operation. With no firework star in
 * it, it makes up a star at random from its dyes, gunpowder and shape
 * and effect items; else it sends up one of its stars. The more power
 * it gets past the least, the less often it uses up what it takes; with
 * Infinity on it, it uses up nothing.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FireworkMachineBlockEntity extends DriveBlockEntity
        implements Cycled, MachineContainer, MenuProvider {
    public static final int SIZE = 27;
    static final long MIN_POWER = 65536;
    static final int MIN_SPEED = 4096;
    /* Past the least power, each further eight times it halves, thirds... the odds of using an item up */
    static final int SPARE_STEP = 8;
    static final int MAX_FLIGHT = 3;

    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();
    private static final List<Shape> SHAPES = List.of(
            new Shape(s -> s.is(Items.FIRE_CHARGE), FireworkExplosion.Shape.LARGE_BALL),
            new Shape(s -> s.is(Items.GOLD_NUGGET), FireworkExplosion.Shape.STAR),
            new Shape(s -> s.is(Items.FEATHER), FireworkExplosion.Shape.BURST),
            new Shape(s -> s.is(ItemTags.SKULLS), FireworkExplosion.Shape.CREEPER));

    private record Shape(Predicate<ItemStack> item, FireworkExplosion.Shape shape) {
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final MachineEnchantments enchantments = new MachineEnchantments(Set.of(Enchantments.INFINITY));
    private int ticks;

    public FireworkMachineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FIREWORK_MACHINE.get(), pos, state);
    }

    @Override
    public MachineEnchantments enchantments() {
        return enchantments;
    }

    public static boolean isIngredient(ItemStack s) {
        return s.is(Items.GUNPOWDER) || s.is(Items.PAPER) || s.has(DataComponents.DYE) || s.is(Items.DIAMOND)
                || s.is(Items.GLOWSTONE_DUST) || s.is(Items.FIREWORK_STAR)
                || SHAPES.stream().anyMatch(sh -> sh.item().test(s));
    }

    /** Ticks between rockets at {@code omega} rad/s. */
    static int operationTicks(int omega) {
        return (int) Math.max(1, 300 - 16 * (Math.log(Math.max(omega, 1)) / Math.log(2)));
    }

    /* Full strength while it has not what a rocket takes */
    public int signal() {
        boolean dye = holds(s -> s.has(DataComponents.DYE));
        return holds(Items.PAPER) && dye && count(Items.GUNPOWDER) >= 2
                || holds(Items.GUNPOWDER) && holds(Items.FIREWORK_STAR) ? 0 : 15;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.power() < MIN_POWER || in.omega() < MIN_SPEED) {
            return;
        }
        if (++ticks < operationTicks(in.omega())) {
            return;
        }
        ticks = 0;
        if (signal() > 0) {
            return;
        }
        ItemStack rocket = rocket(level, in.power());
        if (rocket != null) {
            level.addFreshEntity(new FireworkRocketEntity(level, worldPosition.getX() + 0.5,
                    worldPosition.getY() + 1.25, worldPosition.getZ() + 0.5, rocket));
        }
        setChanged();
    }

    private @Nullable ItemStack rocket(ServerLevel level, long power) {
        RandomSource rand = level.getRandom();
        List<FireworkExplosion> stars;
        if (!holds(Items.FIREWORK_STAR)) {
            FireworkExplosion star = madeUpStar(rand, power);
            if (star == null) {
                return null;
            }
            stars = List.of(star);
        } else if (holds(Items.PAPER) && holds(Items.GUNPOWDER)) {
            stars = heldStar(rand, power);
        } else {
            return null;
        }
        int flight = 0;
        int wanted = 1 + rand.nextInt(MAX_FLIGHT);
        for (int i = 0; i < wanted && take(s -> s.is(Items.GUNPOWDER), rand, power) != null; i++) {
            flight++;
        }
        if (flight == 0 || take(s -> s.is(Items.PAPER), rand, power) == null) {
            return null;
        }
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(flight, stars));
        return rocket;
    }

    /* The explosion of one of the stars it holds, picked at random; none for a blank star */
    private List<FireworkExplosion> heldStar(RandomSource rand, long power) {
        FireworkExplosion star = take(s -> s.is(Items.FIREWORK_STAR), rand, power)
                .get(DataComponents.FIREWORK_EXPLOSION);
        return star == null ? List.of() : List.of(star);
    }

    /* A star of a random dye, shape and effects from what it holds; null without dye or gunpowder */
    private @Nullable FireworkExplosion madeUpStar(RandomSource rand, long power) {
        ItemStack dye = take(s -> s.has(DataComponents.DYE), rand, power);
        if (dye == null || take(s -> s.is(Items.GUNPOWDER), rand, power) == null) {
            return null;
        }
        List<Shape> held = SHAPES.stream().filter(sh -> holds(sh.item())).toList();
        FireworkExplosion.Shape shape = FireworkExplosion.Shape.SMALL_BALL;
        if (!held.isEmpty()) {
            Shape sh = held.get(rand.nextInt(held.size()));
            take(sh.item(), rand, power);
            shape = sh.shape();
        }
        boolean trail = rand.nextBoolean() && take(s -> s.is(Items.DIAMOND), rand, power) != null;
        boolean twinkle = rand.nextBoolean() && take(s -> s.is(Items.GLOWSTONE_DUST), rand, power) != null;
        IntList fade = IntList.of();
        if (rand.nextBoolean()) {
            ItemStack fadeDye = take(s -> s.has(DataComponents.DYE), rand, power);
            if (fadeDye != null) {
                fade = IntList.of(colour(fadeDye));
            }
        }
        return new FireworkExplosion(shape, IntList.of(colour(dye)), fade, trail, twinkle);
    }

    private static int colour(ItemStack dye) {
        return dye.getOrDefault(DataComponents.DYE, DyeColor.WHITE).getFireworkColor();
    }

    /* Odds of using up an item: 1 in 1 + (power / MIN_POWER) / SPARE_STEP */
    private static boolean spend(RandomSource rand, long power) {
        return rand.nextInt((int) Math.min(Integer.MAX_VALUE, 1 + power / MIN_POWER / SPARE_STEP)) == 0;
    }

    /* A copy of one item of a random kind that matches, used up by the odds; null if it holds none */
    private @Nullable ItemStack take(Predicate<ItemStack> kind, RandomSource rand, long power) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < SIZE; i++) {
            if (!items.get(i).isEmpty() && kind.test(items.get(i))) {
                slots.add(i);
            }
        }
        if (slots.isEmpty()) {
            return null;
        }
        ItemStack s = items.get(slots.get(rand.nextInt(slots.size())));
        ItemStack one = s.copyWithCount(1);
        if (enchantments.level(Enchantments.INFINITY) == 0 && spend(rand, power)) {
            s.shrink(1);
        }
        return one;
    }

    private boolean holds(Predicate<ItemStack> kind) {
        return items.stream().anyMatch(s -> !s.isEmpty() && kind.test(s));
    }

    private boolean holds(Item item) {
        return holds(s -> s.is(item));
    }

    private int count(Item item) {
        return items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 1;
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return operationTicks(input().omega());
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isIngredient(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return isIngredient(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return ChestMenu.threeRows(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }
}
