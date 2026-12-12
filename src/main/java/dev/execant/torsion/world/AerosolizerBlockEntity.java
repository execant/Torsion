/*
 * Aerosolizer: turns potions into a mist that keeps their effects on
 * everything living in the room round it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class AerosolizerBlockEntity extends DriveBlockEntity implements Ranged, MachineContainer, MenuProvider {
    public static final int CHAMBERS = 9;
    public static final int CAPACITY = 64;
    static final long MIN_POWER = 16384;
    /* How far the room may reach along each axis */
    public static final int RANGE = 128;
    /* A chamber mists once in this many ticks, shared out among chambers holding the same potion */
    static final int PERIOD = 20;
    /* Each chamber loses a dose in this many ticks */
    static final int DECAY = 2400;
    static final int EFFECT_TICKS = 100;
    /* Doses from a long potion; others give one */
    static final int LONG_DOSES = 3;

    public static final int DATA = 2 * CHAMBERS;
    private static final int[] SLOTS = IntStream.range(0, CHAMBERS).toArray();

    /* A potion's lasting effect, and whether it was the strong one; doses only mix with their own kind */
    private record Mist(Holder<MobEffect> effect, boolean strong) {
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(CHAMBERS, ItemStack.EMPTY);
    private final @Nullable Mist[] mists = new Mist[CHAMBERS];
    private final int[] doses = new int[CHAMBERS];
    private final int[] since = new int[CHAMBERS];
    private int age;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            if (i < CHAMBERS) {
                return doses[i];
            }
            Mist m = mists[i - CHAMBERS];
            return m == null ? 0 : 1 + BuiltInRegistries.MOB_EFFECT.getId(m.effect().value());
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public AerosolizerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.AEROSOLIZER.get(), pos, state);
    }

    public int doses(int chamber) {
        return doses[chamber];
    }

    public int signal() {
        return IntStream.of(doses).sum() * 15 / (CHAMBERS * CAPACITY);
    }

    private static @Nullable Mist mist(ItemStack stack) {
        PotionContents p = stack.get(DataComponents.POTION_CONTENTS);
        if (p == null || !stack.is(Items.POTION)) {
            return null;
        }
        for (MobEffectInstance e : p.getAllEffects()) {
            if (!e.getEffect().value().isInstantaneous()) {
                return new Mist(e.getEffect(), e.getAmplifier() > 0);
            }
        }
        return null;
    }

    private static int dosesIn(ItemStack stack) {
        PotionContents p = stack.get(DataComponents.POTION_CONTENTS);
        boolean extended = p != null && p.potion().map(h -> h.getRegisteredName().contains(":long_")).orElse(false);
        return stack.getCount() * (extended ? LONG_DOSES : 1);
    }

    private int copies(Mist m) {
        int n = 0;
        for (int i = 0; i < CHAMBERS; i++) {
            n += m.equals(mists[i]) && doses[i] > 0 ? 1 : 0;
        }
        return n;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        drink();
        if (in.power() < MIN_POWER) {
            return;
        }
        boolean old = ++age >= DECAY;
        if (old) {
            age = 0;
        }
        AABB room = null;
        for (int i = 0; i < CHAMBERS; i++) {
            Mist m = mists[i];
            if (m == null) {
                continue;
            }
            if (++since[i] >= PERIOD / copies(m)) {
                since[i] = 0;
                room = room == null ? room(level) : room;
                spray(level, room, m);
            }
            if (old && --doses[i] <= 0) {
                empty(i);
            }
        }
    }

    /* Potions in the slots are poured into their chambers, leaving the bottles */
    private void drink() {
        for (int i = 0; i < CHAMBERS; i++) {
            ItemStack stack = items.get(i);
            Mist m = mist(stack);
            int n = dosesIn(stack);
            if (m == null || mists[i] != null && !mists[i].equals(m) || doses[i] + n > CAPACITY) {
                continue;
            }
            mists[i] = m;
            doses[i] += n;
            items.set(i, new ItemStack(Items.GLASS_BOTTLE, stack.getCount()));
            setChanged();
        }
    }

    private void empty(int i) {
        doses[i] = 0;
        mists[i] = null;
        setChanged();
    }

    /* Out along each axis to the first opaque block, at most RANGE */
    private AABB room(ServerLevel level) {
        int[] reach = new int[6];
        for (Direction d : Direction.values()) {
            int n = 0;
            while (n + 1 < RANGE && !level.getBlockState(worldPosition.relative(d, n + 1)).isSolidRender()) {
                n++;
            }
            reach[d.ordinal()] = n;
        }
        return new AABB(worldPosition.getX() - reach[Direction.WEST.ordinal()],
                worldPosition.getY() - reach[Direction.DOWN.ordinal()],
                worldPosition.getZ() - reach[Direction.NORTH.ordinal()],
                worldPosition.getX() + 1 + reach[Direction.EAST.ordinal()],
                worldPosition.getY() + 1 + reach[Direction.UP.ordinal()],
                worldPosition.getZ() + 1 + reach[Direction.SOUTH.ordinal()]);
    }

    /* One more level for each other chamber holding the same potion */
    private void spray(ServerLevel level, AABB room, Mist m) {
        int amplifier = copies(m) - 1;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, room, LivingEntity::isAlive)) {
            e.addEffect(new MobEffectInstance(m.effect(), EFFECT_TICKS, amplifier));
        }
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
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(Items.POTION);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return stack.is(Items.GLASS_BOTTLE);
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
        return new AerosolizerMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        for (int i = 0; i < CHAMBERS; i++) {
            Mist m = mists[i];
            if (m != null) {
                out.putString("effect" + i, m.effect().getRegisteredName());
                out.putBoolean("strong" + i, m.strong());
                out.putInt("doses" + i, doses[i]);
            }
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        for (int i = 0; i < CHAMBERS; i++) {
            Identifier id = Identifier.tryParse(in.getStringOr("effect" + i, ""));
            var effect = id == null ? null : BuiltInRegistries.MOB_EFFECT.get(id).orElse(null);
            mists[i] = effect == null ? null : new Mist(effect, in.getBooleanOr("strong" + i, false));
            doses[i] = mists[i] == null ? 0 : Math.clamp(in.getIntOr("doses" + i, 0), 0, CAPACITY);
        }
    }

    @Override
    public int range() {
        return RANGE;
    }

    @Override
    public int maxRange() {
        return RANGE;
    }
}
