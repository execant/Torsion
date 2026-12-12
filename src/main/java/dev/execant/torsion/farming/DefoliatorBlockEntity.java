/*
 * Defoliator: sprays poison over the land round it, killing off leaves,
 * logs and plants and sickening whatever lives near them
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class DefoliatorBlockEntity extends DriveBlockEntity
        implements Ranged, MachineContainer, MenuProvider, FluidPort {
    public static final int CAPACITY = 4000;
    public static final int PER_POTION = 1000;
    static final long MIN_POWER = 16384;
    static final int MAX_RANGE = 128;
    /* Living things this close to a block it kills are poisoned */
    static final int SICKENS = 3;
    static final int POISON_TICKS = 50;
    static final int POISON_LEVEL = 3;
    static final float SICK_DAMAGE = 0.5F;

    public static final int POTION = 0;
    public static final int BOTTLES = 1;
    private static final int[] SLOTS = {POTION, BOTTLES};

    public static final int DATA = 2;
    public static final int POISON = 0;
    public static final int RANGE = 1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int poison;
    private int range;
    private final IntTank tank = new IntTank(TorsionFluids.POISON.source(), () -> CAPACITY, () -> poison,
            n -> poison = n, this::setChanged);
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == POISON ? poison : range;
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public DefoliatorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DEFOLIATOR.get(), pos, state);
    }

    public static boolean poisonous(ItemStack stack) {
        PotionContents p = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        return stack.is(Items.POTION)
                && (p.is(Potions.POISON) || p.is(Potions.LONG_POISON) || p.is(Potions.STRONG_POISON));
    }

    public int poison() {
        return poison;
    }

    @Override
    public int range() {
        return range;
    }

    /* Eight blocks of reach for each doubling of torque */
    static int range(Drive in) {
        return in.torque() < 1 ? 0 : (int) Math.min(8 * Math.log(in.torque()) / Math.log(2), MAX_RANGE);
    }

    static int passes(Drive in) {
        return in.power() < MIN_POWER ? 0 : 2 * (int) Math.sqrt(in.omega());
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        range = range(in);
        pour();
        RandomSource r = level.getRandom();
        for (int i = passes(in); i > 0 && poison > 0; i--) {
            BlockPos p = worldPosition.offset(r.nextInt(2 * range + 1) - range, r.nextInt(2 * range + 1) - range,
                    r.nextInt(2 * range + 1) - range);
            kill(level, p);
        }
    }

    /* A potion at a time while it fits, its bottle kept */
    private void pour() {
        ItemStack bottles = items.get(BOTTLES);
        if (!poisonous(items.get(POTION)) || poison + PER_POTION > CAPACITY
                || !bottles.isEmpty() && (!bottles.is(Items.GLASS_BOTTLE) || bottles.getCount() >= 64)) {
            return;
        }
        items.get(POTION).shrink(1);
        if (bottles.isEmpty()) {
            items.set(BOTTLES, new ItemStack(Items.GLASS_BOTTLE));
        } else {
            bottles.grow(1);
        }
        poison += PER_POTION;
        setChanged();
    }

    static boolean withers(BlockState s) {
        return s.is(BlockTags.LEAVES) || WoodcutterBlockEntity.trunk(s) || s.getBlock() instanceof VegetationBlock
                || s.getBlock() instanceof VineBlock || s.getBlock() instanceof CactusBlock
                || s.getBlock() instanceof SugarCaneBlock || s.getBlock() instanceof BambooStalkBlock
                || s.getBlock() instanceof CocoaBlock;
    }

    private void kill(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (!withers(s)) {
            return;
        }
        level.destroyBlock(p, true);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.4,
                0.4, 0.4, 0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p).inflate(SICKENS))) {
            e.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, POISON_LEVEL));
            e.hurtServer(level, level.damageSources().generic(), SICK_DAMAGE);
        }
        poison--;
        setChanged();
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

    /* Piped in from the sides only */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == null || side.getAxis().isHorizontal() ? tank : null;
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
        return slot == POTION && poisonous(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == BOTTLES;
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
        return new DefoliatorMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("poison", poison);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        poison = Math.clamp(in.getIntOr("poison", 0), 0, CAPACITY);
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
