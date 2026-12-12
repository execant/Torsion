/*
 * Vacuum: draws loose items and experience toward itself and swallows
 * them, and empties the inventories at its sides
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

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
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class VacuumBlockEntity extends DriveBlockEntity implements Ranged, MachineContainer, MenuProvider {
    static final long MIN_POWER = 16384;
    public static final int SIZE = 54;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();
    /* Range grows a block for each FALLOFF watts past the least, from 8 up to MAX_RANGE */
    static final int RANGE = 8;
    static final long FALLOFF = 4096;
    static final int MAX_RANGE = 128;
    static final double PULL_LIMIT = 0.125;

    public static final int EXPERIENCE = 0;
    static final int DATA = 1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int experience;
    private int ticks;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return experience;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public VacuumBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.VACUUM.get(), pos, state);
    }

    public int experience() {
        return experience;
    }

    static int range(long power) {
        return (int) Math.min(RANGE + power / FALLOFF, MAX_RANGE);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.power() < MIN_POWER || ++ticks < 2) {
            return;
        }
        ticks = 0;
        pull(level, in.power());
        swallow(level);
        empty(level, in.power() / MIN_POWER >= 4);
    }

    /* Loose items and orbs in range speed toward it, harder the closer they are; old ones circle round obstacles */
    private void pull(ServerLevel level, long power) {
        AABB box = new AABB(worldPosition).inflate(range(power));
        double v = Math.max(1, power / 1048576D);
        Vec3 c = Vec3.atCenterOf(worldPosition);
        for (Entity e : level.getEntitiesOfClass(Entity.class, box,
                e -> e.isAlive() && (e instanceof ItemEntity || e instanceof ExperienceOrb) && e.tickCount > 5)) {
            double dx = c.x - e.getX();
            double dy = c.y - e.getY();
            double dz = c.z - e.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (e.tickCount > 50 && dist > 1.5 && e.tickCount % 400 < 80) {
                double t = level.getGameTime() / 25D;
                dx += 2.875 * Math.cos(t);
                dz += 2.875 * Math.sin(t);
            }
            double d2 = dist * dist;
            Vec3 add = new Vec3(Math.clamp(v * dx / d2, -PULL_LIMIT, PULL_LIMIT),
                    Math.clamp(v * dy / d2 / 2, -PULL_LIMIT, PULL_LIMIT)
                            + (e.getY() < worldPosition.getY() ? PULL_LIMIT : 0),
                    Math.clamp(v * dz / d2, -PULL_LIMIT, PULL_LIMIT));
            e.setDeltaMovement(e.getDeltaMovement().add(add));
            e.hurtMarked = true;
        }
    }

    /* What reaches it goes inside while there is room; orbs add to the experience it keeps */
    private void swallow(ServerLevel level) {
        AABB close = new AABB(worldPosition).inflate(0.25);
        ResourceHandler<ItemResource> mine = VanillaContainerWrapper.of(this);
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, close, ItemEntity::isAlive)) {
            if (e.hasPickUpDelay()) {
                continue;
            }
            ItemStack s = e.getItem();
            int put;
            try (Transaction tx = Transaction.openRoot()) {
                put = mine.insert(ItemResource.of(s), s.getCount(), tx);
                tx.commit();
            }
            if (put > 0) {
                level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS,
                        0.1F + 0.5F * level.getRandom().nextFloat(), level.getRandom().nextFloat());
            }
            if (put < s.getCount()) {
                e.setItem(s.copyWithCount(s.getCount() - put));
                return;
            }
            e.discard();
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, close, ExperienceOrb::isAlive)) {
            experience += orb.getValue();
            orb.discard();
            level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.1F,
                    0.5F * ((level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.7F + 1.8F));
            setChanged();
        }
    }

    /* Inventories at its four sides, other vacuums aside: whole stacks at four times its least power, else one */
    private void empty(ServerLevel level, boolean stacks) {
        ResourceHandler<ItemResource> mine = VanillaContainerWrapper.of(this);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = worldPosition.relative(d);
            if (level.getBlockEntity(p) instanceof VacuumBlockEntity) {
                continue;
            }
            ResourceHandler<ItemResource> from = level.getCapability(Capabilities.Item.BLOCK, p, d.getOpposite());
            if (from == null) {
                continue;
            }
            for (int i = 0; i < from.size(); i++) {
                ItemResource r = from.getResource(i);
                if (r.isEmpty()) {
                    continue;
                }
                try (Transaction tx = Transaction.openRoot()) {
                    int got = from.extract(i, r, stacks ? from.getAmountAsInt(i) : 1, tx);
                    if (got > 0 && mine.insert(r, got, tx) == got) {
                        tx.commit();
                    }
                }
            }
        }
    }

    /** Lets out the experience it keeps as orbs around it. */
    public void release() {
        if (level instanceof ServerLevel server && experience > 0) {
            Vec3 at = Vec3.atBottomCenterOf(worldPosition).add(server.getRandom().nextFloat() * 2 - 1,
                    server.getRandom().nextFloat() * 2, server.getRandom().nextFloat() * 2 - 1);
            ExperienceOrb.award(server, at, experience);
            experience = 0;
            setChanged();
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
        release();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new VacuumMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("experience", experience);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        experience = Math.max(0, in.getIntOr("experience", 0));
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
