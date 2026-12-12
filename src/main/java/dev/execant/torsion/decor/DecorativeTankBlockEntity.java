/*
 * Decorative tank: holds the fluid it shows
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

public final class DecorativeTankBlockEntity extends BlockEntity {
    private Fluid fluid = Fluids.EMPTY;

    public DecorativeTankBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DECORATIVE_TANK.get(), pos, state);
    }

    public Fluid fluid() {
        return fluid;
    }

    /* The block takes its light from here; the chunk keeps it as it saves */
    private void light() {
        if (level != null && !level.isClientSide()) {
            AuxiliaryLightManager lights = level.getAuxLightManager(worldPosition);
            if (lights != null) {
                lights.setLightAt(worldPosition, fluid.getFluidType().getLightLevel());
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        AuxiliaryLightManager lights = level == null ? null : level.getAuxLightManager(pos);
        if (lights != null) {
            lights.removeLightAt(pos);
        }
    }

    /* Only a full item fills the tank */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        SimpleFluidContent c = components.getOrDefault(TorsionComponents.STORED_FLUID, SimpleFluidContent.EMPTY);
        fluid = c.getAmount() >= DecorativeTankItem.FILL ? c.getFluid() : Fluids.EMPTY;
        light();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (fluid != Fluids.EMPTY) {
            components.set(TorsionComponents.STORED_FLUID,
                    SimpleFluidContent.copyOf(new FluidStack(fluid, DecorativeTankItem.FILL)));
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("fluid");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (fluid != Fluids.EMPTY) {
            out.store("fluid", BuiltInRegistries.FLUID.byNameCodec(), fluid);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
