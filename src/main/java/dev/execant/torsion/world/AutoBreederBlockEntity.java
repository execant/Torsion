/*
 * Autobreeder: calls grown animals in range to its trough and feeds those
 * that reach it, so they fall in love
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AutoBreederBlockEntity extends DriveBlockEntity implements Ranged, MachineContainer, MenuProvider {
    public static final int SIZE = 18;
    static final long MIN_POWER = 16384;
    /* Reach is BASE_RANGE blocks, one more for each STEP watts over the least, up to MAX_RANGE */
    static final int BASE_RANGE = 8;
    static final long STEP = 2048;
    static final int MAX_RANGE = 24;
    /* Animals are called once a second, and fed within this distance of its centre */
    static final int CALL_PERIOD = 20;
    static final double REACH = 2.4;

    /** What any animal might eat; data, so other mods' feed can join. */
    public static final TagKey<Item> FEED = TagKey.create(Registries.ITEM, Torsion.id("breeding_feed"));
    /** Animals that take canola husks as well as their own food. */
    public static final TagKey<EntityType<?>> HUSK_EATERS = TagKey.create(Registries.ENTITY_TYPE,
            Torsion.id("eats_canola_husks"));

    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int age;

    public AutoBreederBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.AUTO_BREEDER.get(), pos, state);
    }

    static int range(long power) {
        return (int) Math.min(MAX_RANGE, BASE_RANGE + (power - MIN_POWER) / STEP);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (in.power() < MIN_POWER) {
            return;
        }
        boolean call = ++age >= CALL_PERIOD;
        if (call) {
            age = 0;
        }
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        AABB box = new AABB(worldPosition).inflate(range(in.power()));
        for (Animal a : level.getEntitiesOfClass(Animal.class, box, Animal::isAlive)) {
            int slot = feed(a);
            if (slot < 0 || a.getAge() != 0 || a instanceof TamableAnimal t && t.isOrderedToSit()) {
                continue;
            }
            if (a.distanceToSqr(centre) <= REACH * REACH) {
                if (a.canFallInLove() && (!(a instanceof TamableAnimal t) || t.isTame())) {
                    a.setInLove(null);
                    items.get(slot).shrink(1);
                    setChanged();
                }
            } else if (call && !a.isInLove()) {
                a.getNavigation().moveTo(centre.x, centre.y, centre.z, 1);
            }
        }
    }

    /* The first slot holding something the animal eats, or -1 */
    private int feed(Animal a) {
        for (int i = 0; i < SIZE; i++) {
            ItemStack s = items.get(i);
            if (!s.isEmpty() && (a.isFood(s) || s.is(TorsionItems.CANOLA_HUSKS.get()) && a.is(HUSK_EATERS))) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == Direction.DOWN ? 1 : 0;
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
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(FEED);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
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
        return new AutoBreederMenu(id, inv, this);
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
