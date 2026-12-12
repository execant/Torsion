/*
 * Weather controller: driven from below with open sky above, it fires
 * charges into the clouds to clear them with sawdust or seed rain with
 * silver iodide, adding redstone for thunder or glowstone for a storm
 * that keeps throwing lightning about
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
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
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class WeatherControllerBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider {
    public static final int SIZE = 18;
    static final long MIN_POWER = 32768;
    /* Ticks it rests after a firing: this, and up to as many again and half once more */
    static final int COOLDOWN = 200;
    static final int COOLDOWN_SPREAD = 400;
    /* A storm strikes within this of it, about once a second */
    static final int STORM_REACH = 64;
    static final int STORM_ODDS = 20;
    /* How long a fired charge flies before it is gone */
    static final int CHARGE_LIFE = 100;

    private static final TagKey<Item> WOOD_DUST = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath("c", "dusts/wood"));

    enum Weather {
        CLEAR, RAIN, THUNDER, STORM;

        boolean wet() {
            return this != CLEAR;
        }

        boolean thunder() {
            return this == THUNDER || this == STORM;
        }
    }

    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int cooldown;
    private @Nullable Weather made;

    public WeatherControllerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.WEATHER_CONTROLLER.get(), pos, state);
    }

    private static boolean sawdust(ItemStack s) {
        return s.is(TorsionItems.SAWDUST.get()) || s.is(WOOD_DUST);
    }

    private static boolean iodide(ItemStack s) {
        return s.is(TorsionItems.SILVER_IODIDE.get());
    }

    private static boolean redstone(ItemStack s) {
        return s.is(Items.REDSTONE);
    }

    private static boolean glowstone(ItemStack s) {
        return s.is(Items.GLOWSTONE_DUST);
    }

    /** Whether {@code stack} is part of any charge. */
    public static boolean charge(ItemStack stack) {
        return sawdust(stack) || iodide(stack) || redstone(stack) || glowstone(stack);
    }

    /* The charge it would fire: sawdust before iodide, redstone before glowstone */
    private static List<Predicate<ItemStack>> parts(Weather w) {
        return switch (w) {
            case CLEAR -> List.of(WeatherControllerBlockEntity::sawdust);
            case RAIN -> List.of(WeatherControllerBlockEntity::iodide);
            case THUNDER -> List.of(WeatherControllerBlockEntity::iodide, WeatherControllerBlockEntity::redstone);
            case STORM -> List.of(WeatherControllerBlockEntity::iodide, WeatherControllerBlockEntity::glowstone);
        };
    }

    private @Nullable Weather wanted() {
        if (slot(WeatherControllerBlockEntity::sawdust) >= 0) {
            return Weather.CLEAR;
        }
        if (slot(WeatherControllerBlockEntity::iodide) < 0) {
            return null;
        }
        if (slot(WeatherControllerBlockEntity::redstone) >= 0) {
            return Weather.THUNDER;
        }
        return slot(WeatherControllerBlockEntity::glowstone) >= 0 ? Weather.STORM : Weather.RAIN;
    }

    private int slot(Predicate<ItemStack> part) {
        for (int i = 0; i < SIZE; i++) {
            if (!items.get(i).isEmpty() && part.test(items.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean already(ServerLevel level, Weather w) {
        return level.isRaining() == w.wet() && level.isThundering() == w.thunder();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (cooldown > 0) {
            cooldown--;
        }
        if (in.power() < MIN_POWER || !level.canSeeSky(worldPosition.above())) {
            return;
        }
        if (made == Weather.STORM) {
            storm(level);
        }
        if (cooldown > 0) {
            return;
        }
        Weather want = wanted();
        if (want == null) {
            made = null;
            return;
        }
        /* A storm over plain thunder is the same sky, but still worth the glowstone */
        if (already(level, want) && (want != Weather.STORM || made == Weather.STORM)) {
            made = want;
            return;
        }
        fire(level, want);
    }

    private void fire(ServerLevel level, Weather w) {
        RandomSource r = level.getRandom();
        for (Predicate<ItemStack> part : parts(w)) {
            launch(level, items.get(slot(part)).split(1));
        }
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1, 1);
        MinecraftServer server = level.getServer();
        switch (w) {
            case CLEAR -> server.setWeatherParameters(ServerLevel.RAIN_DELAY.sample(r), 0, false, false);
            case RAIN -> server.setWeatherParameters(0, ServerLevel.RAIN_DURATION.sample(r), true, false);
            case THUNDER, STORM -> server.setWeatherParameters(0, ServerLevel.THUNDER_DURATION.sample(r), true, true);
        }
        made = w;
        cooldown = COOLDOWN + r.nextInt(COOLDOWN_SPREAD);
        setChanged();
    }

    /* The spent charge shoots up out of sight and is gone */
    private void launch(ServerLevel level, ItemStack charge) {
        RandomSource r = level.getRandom();
        ItemEntity e = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0625,
                worldPosition.getZ() + 0.5, charge, (r.nextDouble() - 0.5) * 0.4, 3, (r.nextDouble() - 0.5) * 0.4);
        e.setNeverPickUp();
        e.lifespan = CHARGE_LIFE;
        level.addFreshEntity(e);
    }

    private void storm(ServerLevel level) {
        if (!level.isThundering()) {
            level.getServer().setWeatherParameters(0, ServerLevel.THUNDER_DURATION.sample(level.getRandom()), true,
                    true);
        }
        RandomSource r = level.getRandom();
        if (r.nextInt(STORM_ODDS) != 0) {
            return;
        }
        BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, worldPosition.offset(
                r.nextInt(2 * STORM_REACH + 1) - STORM_REACH, 0, r.nextInt(2 * STORM_REACH + 1) - STORM_REACH));
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(Vec3.atBottomCenterOf(at));
            level.addFreshEntity(bolt);
        }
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
        return charge(stack);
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
        return new WeatherControllerMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("cooldown", cooldown);
        out.putInt("made", made == null ? -1 : made.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        cooldown = Math.max(0, in.getIntOr("cooldown", 0));
        int m = in.getIntOr("made", -1);
        made = m >= 0 && m < Weather.values().length ? Weather.values()[m] : null;
    }
}
