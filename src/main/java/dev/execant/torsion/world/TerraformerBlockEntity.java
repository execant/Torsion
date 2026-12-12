/*
 * Terraformer: while it has a redstone signal, turns the land round it,
 * or the columns chosen for it with a tile selector, one 4x4 column at a
 * time into the biome it is set to, from the biome under it, at a cost
 * in power, water and seed stock; with a diamond on hand it lays the new
 * biome's ground as well
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class TerraformerBlockEntity extends DriveBlockEntity
        implements Cycled, MachineContainer, FluidPort, MenuProvider {
    static final int SIZE = 27;
    static final long MIN_POWER = 1024;
    static final Duration DURATION = new Duration(800, 40);
    public static final int CAPACITY = 24000;
    /* Blocks it reaches along each side; it works every 4x4 biome column this touches */
    static final int RANGE = 16;
    static final int CENTRAL = 0;
    static final int TARGET = 1;
    static final int WATER = 2;
    static final int SIGNAL = 3;
    static final int LEFT = 4;
    static final int DATA = 5;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();
    /* Ground it lays down in a new biome, under its top block */
    private static final List<Block> SOIL = List.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT,
            Blocks.PODZOL, Blocks.MYCELIUM, Blocks.SAND, Blocks.RED_SAND, Blocks.TERRACOTTA);

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private @Nullable ResourceKey<Biome> target;
    private int water;
    private final IntTank tank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);
    private int ticks;
    private int left;
    private boolean signal;
    /* Columns chosen with a tile selector, as x and z over 4; when there are none it works its reach */
    private final Set<ColumnPos> chosen = new LinkedHashSet<>();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case CENTRAL -> level == null ? -1 : Terraforms.BIOMES.indexOf(central());
                case TARGET -> target == null ? -1 : Terraforms.BIOMES.indexOf(target);
                case WATER -> water;
                case SIGNAL -> signal ? 1 : 0;
                case LEFT -> left;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public TerraformerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.TERRAFORMER.get(), pos, state);
    }

    public int water() {
        return water;
    }

    public @Nullable ResourceKey<Biome> target() {
        return target;
    }

    private @Nullable ResourceKey<Biome> central() {
        return Terraforms.kind(biome(level, worldPosition));
    }

    /* The biome stored for p's 4x4x4 cell, not the blurred one getBiome reads off its neighbours */
    private static Holder<Biome> biome(Level level, BlockPos p) {
        return level.getNoiseBiome(QuartPos.fromBlock(p.getX()), QuartPos.fromBlock(p.getY()),
                QuartPos.fromBlock(p.getZ()));
    }

    /** Adds the 4x4 column holding p to those it works, unless it has a signal; false if not added. */
    public boolean choose(BlockPos p) {
        if (level == null || level.hasNeighborSignal(worldPosition)) {
            return false;
        }
        chosen.add(new ColumnPos(p.getX() >> 2, p.getZ() >> 2));
        setChanged();
        return true;
    }

    public int chosen() {
        return chosen.size();
    }

    /** Forgets the chosen columns, to work its reach again. */
    public void unchoose() {
        chosen.clear();
        setChanged();
    }

    /** Sets the biome to make, if the biome under it can be turned into it. */
    public void aim(ResourceKey<Biome> to) {
        if (Terraforms.find(central(), to) != null) {
            target = to;
            ticks = 0;
            setChanged();
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        signal = level.hasNeighborSignal(worldPosition);
        if (level.getGameTime() % 20 == 0) {
            left = columns(level).size();
        }
        if (!signal || target == null || in.power() < MIN_POWER || ++ticks < DURATION.ticks(in.omega())) {
            return;
        }
        ticks = 0;
        List<BlockPos> open = columns(level);
        if (!open.isEmpty() && change(level, open.get(level.getRandom().nextInt(open.size())), in.power())) {
            left = open.size() - 1;
        }
    }

    /* The top of the column at x, z, or null where it is not loaded */
    private static @Nullable BlockPos surface(ServerLevel level, int x, int z) {
        if (!level.isLoaded(new BlockPos(x, 0, z))) {
            return null;
        }
        return new BlockPos(x, Math.max(level.getMinY(), level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1), z);
    }

    /* The centre tops of the columns chosen, or else in reach, whose surface can still be made the target */
    private List<BlockPos> columns(ServerLevel level) {
        List<BlockPos> out = new ArrayList<>();
        if (target == null) {
            return out;
        }
        if (!chosen.isEmpty()) {
            for (ColumnPos c : chosen) {
                BlockPos top = surface(level, c.x() * 4 + 2, c.z() * 4 + 2);
                if (top != null && Terraforms.find(Terraforms.kind(biome(level, top)), target) != null) {
                    out.add(top);
                }
            }
            return out;
        }
        int x0 = Math.floorDiv(worldPosition.getX() - RANGE, 4) * 4;
        int z0 = Math.floorDiv(worldPosition.getZ() - RANGE, 4) * 4;
        for (int x = x0; x <= worldPosition.getX() + RANGE; x += 4) {
            for (int z = z0; z <= worldPosition.getZ() + RANGE; z += 4) {
                BlockPos top = surface(level, x + 2, z + 2);
                if (top != null && Terraforms.find(Terraforms.kind(biome(level, top)), target) != null) {
                    out.add(top);
                }
            }
        }
        return out;
    }

    private boolean has(Item item) {
        return items.stream().anyMatch(s -> s.is(item));
    }

    private void take(Item item) {
        for (ItemStack s : items) {
            if (s.is(item)) {
                s.shrink(1);
                return;
            }
        }
    }

    /* Turns the column under top, all of it that is the surface's biome, into the target */
    private boolean change(ServerLevel level, BlockPos top, long power) {
        Terraforms.Change c = Terraforms.find(Terraforms.kind(biome(level, top)), target);
        if (c == null || power < c.power() || water < c.water()) {
            return false;
        }
        for (Terraforms.Need n : c.needs()) {
            if (!has(n.item())) {
                return false;
            }
        }
        Holder<Biome> to = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(c.to());
        BlockPos lo = new BlockPos(top.getX() - 2, level.getMinY(), top.getZ() - 2);
        BlockPos hi = new BlockPos(top.getX() + 1, level.getMaxY(), top.getZ() + 1);
        if (FillBiomeCommand.fill(level, lo, hi, to, b -> Terraforms.kind(b) == c.from(), m -> { }).left()
                .orElse(0) == 0) {
            return false;
        }
        for (Terraforms.Need n : c.needs()) {
            if (level.getRandom().nextFloat() < n.chance()) {
                take(n.item());
            }
        }
        water -= c.water();
        if (has(Items.DIAMOND)) {
            for (int i = 0; i < 16; i++) {
                resurface(level, lo.getX() + i % 4, lo.getZ() + i / 4, c.to());
            }
        }
        setChanged();
        return true;
    }

    private static boolean snowy(ResourceKey<Biome> b) {
        return b == Biomes.SNOWY_PLAINS || b == Biomes.SNOWY_TAIGA || b == Biomes.FROZEN_OCEAN;
    }

    private static @Nullable BlockState top(ResourceKey<Biome> b) {
        if (b == Biomes.OCEAN || b == Biomes.DEEP_OCEAN || b == Biomes.FROZEN_OCEAN) {
            return null;
        }
        Block top = b == Biomes.DESERT ? Blocks.SAND : b == Biomes.BADLANDS ? Blocks.RED_SAND
                : b == Biomes.MUSHROOM_FIELDS ? Blocks.MYCELIUM : b == Biomes.OLD_GROWTH_PINE_TAIGA ? Blocks.PODZOL
                : Blocks.GRASS_BLOCK;
        return top.defaultBlockState();
    }

    private static BlockState filler(ResourceKey<Biome> b) {
        return (b == Biomes.DESERT ? Blocks.SAND : b == Biomes.BADLANDS ? Blocks.TERRACOTTA : Blocks.DIRT)
                .defaultBlockState();
    }

    /* Lays the biome's ground at x, z: its top block and three of filler, snow or ice where it is cold */
    private static void resurface(ServerLevel level, int x, int z, ResourceKey<Biome> b) {
        BlockPos p = surface(level, x, z);
        if (p == null) {
            return;
        }
        BlockState s = level.getBlockState(p);
        if (s.is(Blocks.SNOW) && !snowy(b)) {
            level.removeBlock(p, false);
            p = p.below();
            s = level.getBlockState(p);
        }
        if (s.is(Blocks.WATER) && s.getFluidState().isSource() && b == Biomes.FROZEN_OCEAN) {
            level.setBlockAndUpdate(p, Blocks.ICE.defaultBlockState());
            return;
        }
        if (s.is(Blocks.ICE) && b != Biomes.FROZEN_OCEAN) {
            level.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
            return;
        }
        BlockState top = top(b);
        if (top == null || !SOIL.contains(s.getBlock())) {
            return;
        }
        level.setBlockAndUpdate(p, top);
        for (int i = 1; i <= 3 && SOIL.contains(level.getBlockState(p.below(i)).getBlock()); i++) {
            level.setBlockAndUpdate(p.below(i), filler(b));
        }
        if (snowy(b) && level.getBlockState(p.above()).isAir()) {
            level.setBlockAndUpdate(p.above(), Blocks.SNOW.defaultBlockState());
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
    public int operationTicks() {
        return DURATION.ticks(input().omega());
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return tank;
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
        return new TerraformerMenu(id, inv, this, data, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("water", water);
        out.putInt("ticks", ticks);
        if (target != null) {
            out.putString("target", target.identifier().toString());
        }
        out.putIntArray("chosen", chosen.stream().flatMapToInt(c -> IntStream.of(c.x(), c.z())).toArray());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        ContainerHelper.loadAllItems(in, items);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        Identifier id = Identifier.tryParse(in.getStringOr("target", ""));
        target = id == null ? null : Terraforms.BIOMES.stream().filter(b -> b.identifier().equals(id)).findFirst()
                .orElse(null);
        chosen.clear();
        int[] xz = in.getIntArray("chosen").orElse(new int[0]);
        for (int i = 0; i + 1 < xz.length; i += 2) {
            chosen.add(new ColumnPos(xz[i], xz[i + 1]));
        }
    }
}
