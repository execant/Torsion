/*
 * Splitter: shares torque between two outputs at one speed, or adds two
 * inputs that turn at the same speed
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.function.Consumer;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.power.Spin;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class SplitterBlockEntity extends DriveBlockEntity implements MenuProvider, Gauged {
    /**
     * Torque shares: n gives the in-line output (n-1)/n and the branch 1/n,
     * -n the reverse, 1 halves it.
     */
    public static final int[] RATIOS = {32, 16, 8, 4, 1, -4, -8, -16, -32};
    /** Merging more engines than this needs bedrock gears. */
    public static final int MAX_ENGINES = 4;
    /* Ticks of overload before the gears give way */
    private static final int OVERLOAD_TICKS = 20;

    public final Spin bendSpin = new Spin();
    private int ratio = 1;
    private boolean bedrock;
    private boolean failed;
    private int overload;
    private Drive bend = Drive.NONE;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return ratio;
        }

        @Override
        public void set(int i, int value) {
            ratio = value;
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public SplitterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SPLITTER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(SplitterBlock.FACING);
    }

    public Direction bendFace() {
        return getBlockState().getValue(SplitterBlock.BEND);
    }

    public boolean splitting() {
        return getBlockState().getValue(SplitterBlock.SPLIT);
    }

    public boolean bedrock() {
        return bedrock;
    }

    public boolean failed() {
        return failed;
    }

    public int ratio() {
        return ratio;
    }

    /** The branch's drive: its output when splitting, its input when merging. */
    public Drive bend() {
        return bend;
    }

    public void setRatio(int r) {
        for (int n : RATIOS) {
            if (n == r) {
                ratio = r;
                setChanged();
                return;
            }
        }
    }

    void fitBedrockGears() {
        bedrock = true;
        setChanged();
    }

    private void setBend(Drive next) {
        Drive prev = bend;
        bend = next;
        changed(prev, next);
    }

    private static Drive drive(long torque, int omega) {
        return torque > 0 && omega > 0 ? new Drive((int) Math.min(torque, Drive.LIMIT), omega) : Drive.NONE;
    }

    /** Torque to the in-line output (true) or the branch (false). */
    static int share(int torque, int ratio, boolean inline) {
        if (ratio == 1) {
            return torque / 2;
        }
        int n = Math.abs(ratio);
        boolean larger = inline == ratio > 0;
        return larger ? (int) (torque * ((n - 1.0) / n)) : torque / n;
    }

    /* The branch, which the in and out lines leave out */
    @Override
    public void gauge(Consumer<Component> out) {
        if (!bend.isZero()) {
            out.accept(PowerGaugeItem.side(splitting() ? "side.out" : "side.in", bendFace(), bend));
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        if (failed) {
            setInput(Drive.NONE);
            setOutput(Drive.NONE);
            setBend(Drive.NONE);
        } else if (splitting()) {
            split(level);
        } else {
            merge(level);
        }
    }

    private void split(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        setOutput(drive(share(in.torque(), ratio, true), in.omega()));
        setBend(drive(share(in.torque(), ratio, false), in.omega()));
    }

    private void merge(ServerLevel level) {
        Drive a = DriveSource.read(level, worldPosition, facing().getOpposite());
        Drive b = DriveSource.read(level, worldPosition, bendFace());
        setInput(a);
        setBend(b);
        if (a.isZero() && b.isZero()) {
            overload = 0;
            setOutput(Drive.NONE);
            return;
        }
        Sources from = Sources.of(this, facing().getOpposite(), bendFace());
        if (from.looping()) {
            fail(level);
            return;
        }
        if (a.torque() > 0 && b.torque() > 0 && !bedrock && !from.bedrock() && from.engines() > MAX_ENGINES) {
            /* The output holds its last value while the gears strain */
            Failure.grind(level, worldPosition, SoundEvents.BLAZE_HURT);
            if (++overload > OVERLOAD_TICKS) {
                fail(level);
            }
            return;
        }
        overload = 0;
        setOutput(combine(level, a, b));
    }

    /* Matched speeds add their torques; mismatched ones fight */
    private Drive combine(ServerLevel level, Drive a, Drive b) {
        if (a.omega() == b.omega()) {
            return drive((long) a.torque() + b.torque(), a.omega());
        }
        if (a.omega() == 0 || b.omega() == 0) {
            return a.omega() == 0 ? b : a;
        }
        RandomSource rand = level.getRandom();
        Failure.grind(level, worldPosition, SoundEvents.BLAZE_HURT);
        return drive(rand.nextInt(Math.min(a.torque(), b.torque()) + 1),
                rand.nextInt(Math.max(a.omega(), b.omega()) + 1));
    }

    private void fail(ServerLevel level) {
        failed = true;
        overload = 0;
        setOutput(Drive.NONE);
        setBend(Drive.NONE);
        sync();
        level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                4.0F, Level.ExplosionInteraction.NONE);
    }

    @Override
    protected void animate() {
        super.animate();
        bendSpin.advance(bend.omega());
    }

    @Override
    public double load(Direction face, Load walk) {
        if (failed) {
            return 0;
        }
        if (splitting()) {
            return face == facing().getOpposite()
                    ? walk.next(level, worldPosition, facing()) + walk.next(level, worldPosition, bendFace()) : 0;
        }
        return face == facing().getOpposite() || face == bendFace() ? walk.next(level, worldPosition, facing()) : 0;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (failed) {
            return;
        }
        if (splitting()) {
            if (face == facing() || face == bendFace()) {
                walk.next(level, worldPosition, facing().getOpposite());
            }
        } else if (face == facing()) {
            if (bedrock) {
                walk.bedrockMerger();
            }
            walk.next(level, worldPosition, facing().getOpposite());
            walk.next(level, worldPosition, bendFace());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        if (face == facing()) {
            return output();
        }
        return face == bendFace() && splitting() ? bend : Drive.NONE;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.torsion.splitter");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SplitterMenu(id, this, data);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        bedrock = components.get(TorsionComponents.BEDROCK_GEARS) != null;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (bedrock) {
            components.set(TorsionComponents.BEDROCK_GEARS, Unit.INSTANCE);
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("bedrock");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        saveDrive(out, "bend", bend);
        out.putInt("ratio", ratio);
        out.putBoolean("bedrock", bedrock);
        out.putBoolean("failed", failed);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        bend = loadDrive(in, "bend");
        ratio = 1;
        setRatio(in.getIntOr("ratio", 1));
        bedrock = in.getBooleanOr("bedrock", false);
        failed = in.getBooleanOr("failed", false);
    }
}
