/*
 * Spawner controller: takes over the monster spawner it sits on, which
 * is driven from its sides, spawning from it on a timer of its own
 * whether or not a player is near, or holding it silent
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

public final class SpawnerControllerBlockEntity extends DriveBlockEntity implements Cycled, MenuProvider {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final long MIN_POWER = 131072;
    /* The longest delay, and the least: BASE_DELAY less STEP ticks for each doubling of speed */
    public static final int BASE_DELAY = 800;
    static final int STEP = 40;
    /* Kept from spawning past this many of its mob round it */
    static final int CROWD = 99;
    /* What a silenced spawner's countdown is held at */
    static final int HELD = 5;

    public static final int DATA = 4;
    public static final int DELAY = 0;
    public static final int LEAST = 1;
    public static final int DISABLED = 2;
    public static final int POWERED = 3;

    private int delay = BASE_DELAY;
    private boolean disabled;
    private int count;
    private int least = BASE_DELAY;
    private boolean powered;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case DELAY -> delay;
                case LEAST -> least;
                case DISABLED -> disabled ? 1 : 0;
                default -> powered ? 1 : 0;
            };
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    private static final DustParticleOptions HUSH = new DustParticleOptions(0xD02020, 1);

    public SpawnerControllerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SPAWNER_CONTROLLER.get(), pos, state);
    }

    static int least(double omega) {
        return Math.max(0, BASE_DELAY - STEP * (int) Math.floor(Math.log(Math.max(omega, 1)) / Math.log(2)));
    }

    /** Sets the delay asked for, in ticks; 0 lets the spawner run itself. */
    public void setDelay(int ticks) {
        delay = Math.max(0, ticks);
        count = 0;
        setChanged();
    }

    public void toggle() {
        disabled = !disabled;
        setChanged();
    }

    /* The delay it runs to: the one asked for, but no shorter than its speed allows */
    int period() {
        return Math.max(1, Math.max(delay, least));
    }

    @Override
    protected void tick(ServerLevel level) {
        BlockPos below = worldPosition.below();
        if (!(level.getBlockEntity(below) instanceof SpawnerBlockEntity sp)) {
            setInput(Drive.NONE);
            powered = false;
            return;
        }
        Drive[] sides = new Drive[4];
        for (Direction d : Direction.Plane.HORIZONTAL) {
            sides[d.get2DDataValue()] = DriveSource.read(level, below, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        least = least(in.omega());
        powered = in.power() >= MIN_POWER;
        BaseSpawner s = sp.getSpawner();
        if (!powered || delay == 0) {
            return;
        }
        if (disabled || level.hasNeighborSignal(below)) {
            s.spawnDelay = HELD;
            if (level.getGameTime() % 10 == 0) {
                level.sendParticles(HUSH, below.getX() + 0.5, below.getY() + 0.5, below.getZ() + 0.5, 4, 0.4, 0.4,
                        0.4, 0);
            }
            return;
        }
        Entity shown = s.getOrCreateDisplayEntity(level, below);
        if (shown != null && level.getEntities(shown.getType(), new AABB(below).inflate(16, 24, 16),
                Entity::isAlive).size() >= CROWD) {
            return;
        }
        int period = period();
        if (++count >= period) {
            count = 0;
            cycle(level, below, s);
        }
        /* Never below 2, so the spawner's own count, run down once between ours, cannot reach 0 */
        s.spawnDelay = period - count + 1;
    }

    /* As the spawner would, but with no player needed near and no limit on how many are about */
    private static void cycle(ServerLevel level, BlockPos pos, BaseSpawner s) {
        RandomSource r = level.getRandom();
        SpawnData data = s.getOrCreateNextSpawnData(level, r, pos);
        boolean spawned = false;
        for (int i = 0; i < s.spawnCount; i++) {
            spawned |= spawn(level, pos, s, data, r);
        }
        if (spawned) {
            s.delay(level, pos);
        }
    }

    private static boolean spawn(ServerLevel level, BlockPos pos, BaseSpawner s, SpawnData data, RandomSource r) {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(LOGGER)) {
            ValueInput input = TagValueInput.create(reporter, level.registryAccess(), data.getEntityToSpawn());
            EntityType<?> type = EntityType.by(input).orElse(null);
            if (type == null) {
                return false;
            }
            Vec3 at = input.read("Pos", Vec3.CODEC).orElseGet(() -> new Vec3(
                    pos.getX() + (r.nextDouble() - r.nextDouble()) * s.spawnRange + 0.5,
                    pos.getY() + r.nextInt(3) - 1,
                    pos.getZ() + (r.nextDouble() - r.nextDouble()) * s.spawnRange + 0.5));
            BlockPos block = BlockPos.containing(at);
            boolean allowed = data.getCustomSpawnRules()
                    .map(rules -> (type.getCategory().isFriendly() || level.getDifficulty() != Difficulty.PEACEFUL)
                            && rules.isValidPosition(block, level))
                    .orElseGet(() -> SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.SPAWNER, block, r));
            if (!allowed || !level.noCollision(type.getSpawnAABB(at.x, at.y, at.z))) {
                return false;
            }
            Entity e = EntityType.loadEntityRecursive(input, level, EntitySpawnReason.SPAWNER, x -> {
                x.snapTo(at.x, at.y, at.z, r.nextFloat() * 360, 0);
                return x;
            });
            if (e == null) {
                return false;
            }
            if (e instanceof Mob mob) {
                /* Only a spawner set to a bare mob lets the mob dress itself, as the spawner does */
                boolean bare = data.getEntityToSpawn().size() == 1
                        && data.getEntityToSpawn().getString("id").isPresent();
                EventHooks.finalizeMobSpawnSpawner(mob, level, level.getCurrentDifficultyAt(block),
                        EntitySpawnReason.SPAWNER, null, s, bare);
                data.getEquipment().ifPresent(mob::equip);
                mob.setPersistenceRequired();
            }
            if (!level.tryAddFreshEntityWithPassengers(e)) {
                return false;
            }
            level.levelEvent(LevelEvent.PARTICLES_MOBBLOCK_SPAWN, pos, 0);
            level.gameEvent(e, GameEvent.ENTITY_PLACE, block);
            if (e instanceof Mob mob) {
                mob.spawnAnim();
            }
            return true;
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 0;
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return period();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SpawnerControllerMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("delay", delay);
        out.putBoolean("disabled", disabled);
        out.putInt("count", count);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        delay = Math.max(0, in.getIntOr("delay", BASE_DELAY));
        disabled = in.getBooleanOr("disabled", false);
        count = Math.max(0, in.getIntOr("count", 0));
    }
}
