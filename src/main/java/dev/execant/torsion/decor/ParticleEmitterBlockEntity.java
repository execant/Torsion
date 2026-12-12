/*
 * Particle emitter: while its coil has charge, puffs three particles of
 * the chosen kind a tick into the space two to six blocks above it,
 * always or only with a redstone signal
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import java.util.List;

import dev.execant.torsion.machine.SpringBlockEntity;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ParticleEmitterBlockEntity extends SpringBlockEntity {
    static final int DISCHARGE = 600;
    static final int PER_TICK = 3;
    public static final List<SimpleParticleType> PARTICLES = List.of(ParticleTypes.SMOKE, ParticleTypes.LARGE_SMOKE,
            ParticleTypes.FLAME, ParticleTypes.HEART, ParticleTypes.NOTE, ParticleTypes.PORTAL, ParticleTypes.ENCHANT,
            ParticleTypes.CLOUD, ParticleTypes.LAVA, ParticleTypes.SPLASH, ParticleTypes.CRIT,
            ParticleTypes.ENCHANTED_HIT, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.ANGRY_VILLAGER,
            ParticleTypes.EXPLOSION, ParticleTypes.FIREWORK, ParticleTypes.ITEM_SNOWBALL, ParticleTypes.WITCH);
    /* Menu button past the particles: switches between always and only with a signal */
    public static final int REDSTONE = PARTICLES.size();
    static final int TYPE = 0;
    static final int SIGNAL = 1;
    static final int DATA = 2;

    private int type;
    private boolean redstone;
    private boolean emitting;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == TYPE ? type : redstone ? 1 : 0;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public ParticleEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PARTICLE_EMITTER.get(), pos, state);
    }

    public boolean emitting() {
        return emitting;
    }

    @Override
    protected int discharge() {
        return DISCHARGE;
    }

    public void press(int id) {
        if (id == REDSTONE) {
            redstone = !redstone;
        } else if (id >= 0 && id < PARTICLES.size()) {
            type = id;
        }
        setChanged();
    }

    @Override
    protected void tick(ServerLevel level) {
        emitting = unwind() && (!redstone || level.hasNeighborSignal(worldPosition));
        if (!emitting) {
            return;
        }
        RandomSource r = level.getRandom();
        for (int i = 0; i < PER_TICK; i++) {
            level.sendParticles(PARTICLES.get(type), worldPosition.getX() + r.nextDouble(),
                    worldPosition.getY() + 2 + r.nextDouble() * 4, worldPosition.getZ() + r.nextDouble(), 1, 0, 0, 0,
                    0);
        }
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ParticleEmitterMenu(id, inv, this, data, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("type", type);
        out.putBoolean("redstone", redstone);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        type = Math.clamp(in.getIntOr("type", 0), 0, PARTICLES.size() - 1);
        redstone = in.getBooleanOr("redstone", false);
    }
}
