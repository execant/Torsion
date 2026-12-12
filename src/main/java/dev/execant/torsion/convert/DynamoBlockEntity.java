/*
 * Dynamo: turns the shaft power it takes into Forge Energy and pushes it
 * into whatever takes energy on its face, every tick
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.convert;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Upgradeable;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EmptyEnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class DynamoBlockEntity extends DriveBlockEntity implements Upgradeable, Gauged {
    public static final int MAX_TORQUE = 1024;
    public static final int MAX_TORQUE_FLUX = 2048;
    public static final int MAX_SPEED = 8192;

    private boolean flux;

    public DynamoBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DYNAMO.get(), pos, state);
    }

    /** Energy a tick made from {@code in}, with or without the flux upgrade. */
    public static int energy(Drive in, boolean flux) {
        long watts = (long) Math.min(in.torque(), flux ? MAX_TORQUE_FLUX : MAX_TORQUE)
                * Math.min(in.omega(), MAX_SPEED);
        return (int) (watts / MagnetostaticEngineBlockEntity.WATTS_PER_FE);
    }

    public Direction facing() {
        return getBlockState().getValue(DynamoBlock.FACING);
    }

    public boolean flux() {
        return flux;
    }

    /** What cables find on its face: a source that holds nothing, as it pushes all it makes. */
    public @Nullable EnergyHandler energy(@Nullable Direction side) {
        return side == null || side == facing() ? EmptyEnergyHandler.INSTANCE : null;
    }

    @Override
    protected void tick(ServerLevel level) {
        Direction out = facing();
        setInput(DriveSource.read(level, worldPosition, out.getOpposite()));
        int made = energy(input(), flux);
        if (made == 0) {
            return;
        }
        EnergyHandler to = level.getCapability(Capabilities.Energy.BLOCK, worldPosition.relative(out),
                out.getOpposite());
        if (to != null) {
            try (Transaction tx = Transaction.openRoot()) {
                to.insert(made, tx);
                tx.commit();
            }
        }
    }

    @Override
    public void gauge(Consumer<Component> out) {
        Drive in = input();
        out.accept(PowerGaugeItem.line("generating", energy(in, flux)));
        if (in.torque() > (flux ? MAX_TORQUE_FLUX : MAX_TORQUE) || in.omega() > MAX_SPEED) {
            out.accept(PowerGaugeItem.line("wasted"));
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (flux || !upgrade.is(TorsionItems.FLUX_UPGRADE)) {
            return false;
        }
        flux = true;
        setChanged();
        return true;
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        flux = components.get(TorsionComponents.FLUX) != null;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (flux) {
            components.set(TorsionComponents.FLUX, Unit.INSTANCE);
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("flux");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("flux", flux);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        flux = in.getBooleanOr("flux", false);
    }
}
