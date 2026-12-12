/*
 * Landmine: armed while its coil has charge, it goes off when a
 * creature stands on it without crouching, when an arrow comes within a
 * block of it, now and then of its own accord as its coil runs down,
 * and sometimes when opened. Each gunpowder adds a blast as strong as
 * half a block of TNT; with all four in it also tears out the blocks
 * round it and sets off a ring of TNT five times over. Blaze powder
 * makes the blast burn, a spider eye poisons, TNT throws a ring of lit
 * TNT round it and glass sprays shrapnel eight blocks out.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.machine.SpringBlockEntity;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class LandmineBlockEntity extends SpringBlockEntity {
    static final int DISCHARGE = 360;
    public static final int SIZE = 9;
    /* Slots 1-4 take gunpowder, 5-8 the modifiers */
    public static final int POWDER = 1;
    public static final int MODIFIERS = 5;
    /* Blast strength each gunpowder adds */
    static final float PER_POWDER = 2;
    /* One tick in this many it may fail as its coil runs down */
    static final int AGE_ROLL = 20;
    /* Ring of TNT: how many, how far out, and their fuses */
    static final int RING = 12;
    static final int RING_SPREAD = 5;
    static final int FUSE = 5;
    static final int FUSE_SPREAD = 10;
    /* With every powder slot full: how far it tears out, and how many rings it sets off */
    static final int TEAR = 4;
    static final int RINGS = 5;
    static final int CREEPER_BLAST = 3;
    static final int NEAR = 2;
    static final int SHRAPNEL = 8;

    public LandmineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.LANDMINE.get(), pos, state, SIZE);
    }

    @Override
    protected int discharge() {
        return DISCHARGE;
    }

    public static boolean fits(int slot, ItemStack stack) {
        if (slot == 0) {
            return coil(stack);
        }
        if (slot < MODIFIERS) {
            return stack.is(Items.GUNPOWDER);
        }
        return stack.is(Items.BLAZE_POWDER) || stack.is(Items.SPIDER_EYE) || stack.is(Items.TNT)
                || stack.is(Items.GLASS);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return fits(slot, stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return fits(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 0 && super.canTakeItemThroughFace(slot, stack, side);
    }

    private int charge() {
        return TensionCoilItem.charge(items().getFirst());
    }

    private boolean holds(int from, int to, Item item) {
        for (int i = from; i < to; i++) {
            if (items().get(i).is(item)) {
                return true;
            }
        }
        return false;
    }

    private int powder() {
        int n = 0;
        for (int i = POWDER; i < MODIFIERS; i++) {
            n += items().get(i).is(Items.GUNPOWDER) ? 1 : 0;
        }
        return n;
    }

    @Override
    protected void tick(ServerLevel level) {
        if (charge() <= 0) {
            return;
        }
        unwind();
        if (aged(level.getRandom()) || arrowNear(level) || trodOn(level)) {
            detonate(level);
        }
    }

    /* The less charge left on its coil, the likelier it fails; never on a full one */
    private boolean aged(RandomSource r) {
        int charge = charge();
        return r.nextInt(AGE_ROLL) == 0 && charge < TensionCoilItem.MAX_CHARGE && r.nextInt(1 + charge) == 0;
    }

    private boolean arrowNear(Level level) {
        return !level.getEntitiesOfClass(AbstractArrow.class, new AABB(worldPosition).inflate(1)).isEmpty();
    }

    /* Something standing in the two blocks over it, feet down and not crouching */
    private boolean trodOn(Level level) {
        AABB above = new AABB(worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 3, worldPosition.getZ() + 1);
        return !level.getEntitiesOfClass(LivingEntity.class, above,
                e -> e.onGround() && !e.isShiftKeyDown() && EntitySelector.NO_SPECTATORS.test(e)).isEmpty();
    }

    public void detonate(ServerLevel level) {
        BlockPos pos = worldPosition;
        Vec3 c = Vec3.atCenterOf(pos);
        RandomSource r = level.getRandom();
        boolean flaming = holds(MODIFIERS, SIZE, Items.BLAZE_POWDER);
        boolean poison = holds(MODIFIERS, SIZE, Items.SPIDER_EYE);
        boolean shrapnel = holds(MODIFIERS, SIZE, Items.GLASS);
        if (holds(MODIFIERS, SIZE, Items.TNT)) {
            ring(level, r);
        }
        int powder = powder();
        if (powder == MODIFIERS - POWDER) {
            tear(level);
            for (int i = 0; i < RINGS; i++) {
                ring(level, r);
            }
        }
        float power = PER_POWDER * powder;
        items().clear();
        level.removeBlock(pos, false);
        level.explode(null, c.x, c.y, c.z, power, flaming, Level.ExplosionInteraction.TNT);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(NEAR))) {
            e.hurtServer(level, level.damageSources().explosion(null, null), power * 4);
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400, 0));
            e.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 450, 5));
            if (poison) {
                e.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
            }
            if (e instanceof Creeper) {
                level.explode(e, c.x, c.y, c.z, CREEPER_BLAST, Level.ExplosionInteraction.TNT);
            }
        }
        if (shrapnel) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(SHRAPNEL))) {
                double d = e.position().distanceTo(c);
                e.hurtServer(level, level.damageSources().generic(), d < 4 ? 8 : d < 8 ? 6 : 4);
                level.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(0.5), e.getZ(), 8, 0.4, 0.4, 0.4, 0.2);
            }
        }
    }

    private void ring(ServerLevel level, RandomSource r) {
        for (int i = 0; i < RING; i++) {
            BlockPos at = worldPosition.offset(r.nextInt(2 * RING_SPREAD + 1) - RING_SPREAD,
                    r.nextInt(2 * RING_SPREAD + 1) - RING_SPREAD, r.nextInt(2 * RING_SPREAD + 1) - RING_SPREAD);
            PrimedTnt tnt = new PrimedTnt(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, null);
            tnt.setFuse(FUSE + r.nextInt(FUSE_SPREAD));
            level.addFreshEntity(tnt);
        }
    }

    /* Each block touching it, and every block of the same kind joined to that one within TEAR of the mine */
    private void tear(ServerLevel level) {
        for (Direction d : Direction.values()) {
            BlockPos start = worldPosition.relative(d);
            BlockState s = level.getBlockState(start);
            if (s.isAir() || s.getDestroySpeed(level, start) < 0) {
                continue;
            }
            Block kind = s.getBlock();
            Set<BlockPos> seen = new HashSet<>();
            ArrayDeque<BlockPos> open = new ArrayDeque<>();
            open.add(start);
            seen.add(start);
            while (!open.isEmpty()) {
                BlockPos p = open.poll();
                level.destroyBlock(p, true);
                for (Direction n : Direction.values()) {
                    BlockPos q = p.relative(n);
                    if (q.distSqr(worldPosition) <= TEAR * TEAR && seen.add(q) && level.getBlockState(q).is(kind)) {
                        open.add(q);
                    }
                }
            }
        }
    }

    /* Opening it with little charge left on its coil can set it off: two chances in as many as the charge */
    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        int charge = charge();
        if (charge > 0 && level instanceof ServerLevel server && server.getRandom().nextInt(charge) / 2 == 0) {
            detonate(server);
            return null;
        }
        return new LandmineMenu(id, inv, this);
    }
}
