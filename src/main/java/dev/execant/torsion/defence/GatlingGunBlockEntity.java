/*
 * Gatling gun: a turret needing 64 kW at 1024 rad/s or more, out to 120
 * blocks, its aim wandering up to 0.625 of a block off its mark. Ball
 * bearings go into the first slot of its belt and move along it a slot
 * every 4 ticks. Whenever its clip runs dry it spends 4 seconds
 * reloading, which steps the whole belt on by one into the clip. With
 * a mark in range its barrels spin up over 5 ticks; it then fires a
 * round every tick wherever it points, one in ten of them using up a
 * bearing from the clip.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class GatlingGunBlockEntity extends TurretBlockEntity implements MachineContainer, MenuProvider {
    public static final int CLIP = 36;
    public static final int SIZE = CLIP + 1;
    public static final int RELOAD = 80;
    static final long MIN_POWER = 65536;
    static final int MIN_SPEED = 1024;
    static final int RANGE = 120;
    static final double JITTER = 0.625;
    static final int FEED = 4;
    /* Barrel spin, in degrees a tick */
    static final float SPIN_STEP = 5;
    static final float SPIN_MAX = 25;
    /* The share of shots that use up a bearing */
    static final double SPENT = 0.1;
    private static final int[] LOAD = {0};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private float spin;
    private int reload;
    private int feed;
    /* Client side: how far round the barrels have turned, and when that was last brought up to date */
    private float turned;
    private long turnedAt;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return reload;
        }

        @Override
        public void set(int index, int value) {
            reload = value;
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public GatlingGunBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.GATLING_GUN.get(), pos, state);
    }

    public static boolean isAmmo(ItemStack stack) {
        return stack.is(TorsionItems.named("ball_bearing"));
    }

    @Override
    long minPower() {
        return MIN_POWER;
    }

    @Override
    int minSpeed() {
        return MIN_SPEED;
    }

    @Override
    public int range() {
        return RANGE;
    }

    @Override
    double jitter() {
        return JITTER;
    }

    public float spin() {
        return spin;
    }

    public boolean reloading() {
        return reload > 0;
    }

    /** How far round the barrels have turned, for drawing. */
    public float turned(float partialTick) {
        long now = level.getGameTime();
        if (now != turnedAt) {
            turned = (turned + spin * Math.min(now - turnedAt, 20)) % 360;
            turnedAt = now;
        }
        return turned + spin * partialTick;
    }

    @Override
    void idle(ServerLevel level) {
        spinDown();
    }

    @Override
    void act(ServerLevel level, Drive in, @Nullable Vec3 target) {
        if (feed > 0) {
            feed--;
        } else {
            feed();
        }
        if (reload == 0 && items.get(CLIP).isEmpty()) {
            startReload(level);
        }
        if (reload > 0) {
            if (--reload == 0) {
                step(level);
            }
            return;
        }
        if (target == null) {
            spinDown();
        } else if (spin < SPIN_MAX) {
            setSpin(Math.min(spin + SPIN_STEP, SPIN_MAX));
        } else {
            fire(level);
        }
    }

    /* Moves one stack, or as much of it as fits, a slot nearer the clip, the slot nearest the clip first */
    private void feed() {
        for (int i = CLIP - 1; i > 0; i--) {
            ItemStack from = items.get(i - 1);
            ItemStack to = items.get(i);
            if (from.isEmpty()) {
                continue;
            }
            if (to.isEmpty()) {
                items.set(i, from);
                items.set(i - 1, ItemStack.EMPTY);
            } else if (to.getCount() < to.getMaxStackSize() && ItemStack.isSameItemSameComponents(from, to)) {
                int n = Math.min(to.getMaxStackSize() - to.getCount(), from.getCount());
                to.grow(n);
                from.shrink(n);
            } else {
                continue;
            }
            feed = FEED;
            setChanged();
            return;
        }
    }

    private void startReload(ServerLevel level) {
        reload = RELOAD;
        if (!items.get(CLIP - 1).isEmpty()) {
            level.playSound(null, worldPosition, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.BLOCKS,
                    0.75F, 0.95F);
        }
        setChanged();
    }

    /* The whole belt moves on a slot, its last into the empty clip */
    private void step(ServerLevel level) {
        for (int i = CLIP; i > 0; i--) {
            items.set(i, items.get(i - 1));
        }
        items.set(0, ItemStack.EMPTY);
        level.playSound(null, worldPosition, SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.BLOCKS, 1, 0.75F);
        setChanged();
    }

    private void fire(ServerLevel level) {
        Vec3 v = aim().scale(GatlingRound.SPEED);
        Player placer = placer(level);
        level.addFreshEntity(new GatlingRound(level, worldPosition, muzzle().add(v), v, placer));
        level.playSound(null, worldPosition, SoundEvents.DISPENSER_LAUNCH, SoundSource.BLOCKS, 0.25F, 1.6F);
        if (level.getRandom().nextDouble() < SPENT) {
            items.get(CLIP).shrink(1);
            setChanged();
            if (items.get(CLIP).isEmpty()) {
                startReload(level);
            }
        }
    }

    private void spinDown() {
        setSpin(Math.max(spin - SPIN_STEP, 0));
    }

    private void setSpin(float to) {
        if (spin != to) {
            spin = to;
            sync();
        }
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && isAmmo(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return LOAD;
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
        return new GatlingGunMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putFloat("spin", spin);
        out.putInt("reload", reload);
        out.putInt("feed", feed);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        spin = in.getFloatOr("spin", 0);
        reload = in.getIntOr("reload", 0);
        feed = in.getIntOr("feed", 0);
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }
}
