/*
 * Bait box: lures in its slots call the mobs that want them and drive
 * off the mobs that hate them; an egg kept by a fire hatches
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BaitBoxBlockEntity extends DriveBlockEntity implements Ranged, MachineContainer, MenuProvider {
    public static final int SIZE = 27;
    static final long MIN_POWER = 32768;
    /* Reach is BASE_RANGE blocks, one more for each STEP watts over the least, up to MAX_RANGE */
    static final int BASE_RANGE = 8;
    static final long STEP = 4096;
    static final int MAX_RANGE = 24;
    /* Mobs are looked at every PERIOD ticks, and each is lured at most once in LURE_TICKS */
    static final int PERIOD = 4;
    static final int LURE_TICKS = 20;
    /* One tick in HATCH_CHANCE an egg by a fire hatches, or cooks if lava is by it too */
    static final int HATCH_CHANCE = 20;
    /* Mobs that float or swim are pushed by this share of their offset from it instead */
    static final double DRIFT = 0.02;
    static final double BAT_DRIFT = 0.1;
    static final int FLEE = 16;
    /* A dropped held item cannot be picked up again for this long */
    static final int DROP_DELAY = 200;

    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final Map<Mob, Long> lured = new WeakHashMap<>();

    public BaitBoxBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BAIT_BOX.get(), pos, state);
    }

    static int range(long power) {
        return (int) Math.min(MAX_RANGE, BASE_RANGE + (power - MIN_POWER) / STEP);
    }

    /* Full strength when nothing it holds lures any mob */
    public int signal() {
        for (Bait b : BuiltInRegistries.ENTITY_TYPE.getDataMap(TorsionDataMaps.BAIT).values()) {
            if (items.stream().anyMatch(s -> !s.isEmpty() && (b.attract().test(s) || b.repel().test(s)))) {
                return 0;
            }
        }
        return 15;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.power() < MIN_POWER) {
            return;
        }
        if (level.getGameTime() % PERIOD == 0) {
            int range = range(in.power());
            Vec3 centre = Vec3.atCenterOf(worldPosition);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(worldPosition).inflate(range),
                    m -> m.isAlive() && m.distanceToSqr(centre) <= range * range)) {
                lure(level, mob, centre);
            }
        }
        if (level.getRandom().nextInt(HATCH_CHANCE) == 0) {
            hatch(level);
        }
    }

    private boolean holds(Predicate<ItemStack> lure) {
        return items.stream().anyMatch(s -> !s.isEmpty() && lure.test(s));
    }

    private void lure(ServerLevel level, Mob mob, Vec3 centre) {
        Bait bait = mob.typeHolder().getData(TorsionDataMaps.BAIT);
        if (bait == null || mob instanceof TamableAnimal t && t.isOrderedToSit()) {
            return;
        }
        boolean repel = holds(bait.repel());
        if (!repel && !holds(bait.attract())) {
            return;
        }
        long now = level.getGameTime();
        Long last = lured.get(mob);
        if (last != null && now - last < LURE_TICKS) {
            return;
        }
        lured.put(mob, now);
        if (repel) {
            flee(level, mob, centre);
        } else {
            mob.getNavigation().moveTo(centre.x, centre.y, centre.z, 1);
        }
        drift(mob, centre, repel ? -1 : 1);
    }

    private void flee(ServerLevel level, Mob mob, Vec3 centre) {
        Vec3 away = mob instanceof PathfinderMob p ? DefaultRandomPos.getPosAway(p, FLEE, 7, centre) : null;
        if (away != null) {
            mob.getNavigation().moveTo(away.x, away.y, away.z, 1);
        }
        ItemStack held = mob.getMainHandItem();
        if (held.isEmpty()) {
            return;
        }
        mob.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        RandomSource r = level.getRandom();
        ItemEntity e = new ItemEntity(level, mob.getX(), mob.getEyeY(), mob.getZ(), held,
                0.4 * r.nextDouble() - 0.2, 0.4 * r.nextDouble(), 0.4 * r.nextDouble() - 0.2);
        e.setPickUpDelay(DROP_DELAY);
        level.addFreshEntity(e);
    }

    /* Mobs that do not walk are pushed straight at it or away */
    private static void drift(Mob mob, Vec3 centre, int sign) {
        double k;
        if (mob instanceof Bat) {
            k = BAT_DRIFT;
        } else if (mob instanceof Blaze || mob instanceof Ghast || mob instanceof Squid
                || mob instanceof Slime && !mob.onGround()) {
            k = DRIFT;
        } else {
            return;
        }
        Vec3 v = centre.subtract(mob.position()).scale(sign * k);
        if (mob instanceof Squid && !mob.isInWater()) {
            v = new Vec3(v.x, mob.getDeltaMovement().y, v.z);
        }
        if (mob instanceof Blaze) {
            v = v.multiply(4, 1, 4);
        }
        mob.setDeltaMovement(v);
        mob.hurtMarked = true;
    }

    private void hatch(ServerLevel level) {
        int egg = -1;
        for (int i = 0; i < SIZE && egg < 0; i++) {
            egg = items.get(i).is(Items.EGG) ? i : -1;
        }
        if (egg < 0 || !beside(level, true)) {
            return;
        }
        if (beside(level, false)) {
            ItemStack cooked = new ItemStack(Items.COOKED_CHICKEN);
            for (int i = 0; i < SIZE && !cooked.isEmpty(); i++) {
                ItemStack s = items.get(i);
                if (s.isEmpty()) {
                    items.set(i, cooked);
                    cooked = ItemStack.EMPTY;
                } else if (ItemStack.isSameItemSameComponents(s, cooked) && s.getCount() < s.getMaxStackSize()) {
                    s.grow(1);
                    cooked = ItemStack.EMPTY;
                }
            }
        } else {
            Chicken chick = EntityTypes.CHICKEN.create(level, EntitySpawnReason.BREEDING);
            if (chick != null) {
                RandomSource r = level.getRandom();
                chick.snapTo(worldPosition.getX() + r.nextDouble(), worldPosition.getY() + 0.5 + r.nextDouble(),
                        worldPosition.getZ() + r.nextDouble(), r.nextFloat() * 360, 0);
                level.addFreshEntity(chick);
            }
        }
        items.get(egg).shrink(1);
        setChanged();
    }

    /* Whether fire, or else lava, is on a face of it */
    private boolean beside(ServerLevel level, boolean fire) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(worldPosition.relative(d));
            if (fire ? s.is(BlockTags.FIRE) : s.getFluidState().is(FluidTags.LAVA)) {
                return true;
            }
        }
        return false;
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
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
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
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
    }

    @Override
    public int range() {
        return input().power() < MIN_POWER ? 0 : range(input().power());
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
