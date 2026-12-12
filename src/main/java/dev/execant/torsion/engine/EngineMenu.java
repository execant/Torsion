/*
 * Engine screen's server side: the engine's fuel slots and gauges
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Opened with the engine type written after the menu id. */
public final class EngineMenu extends AbstractContainerMenu {
    public static final int SLOT_Y = 35;
    public static final int BURNER_BUTTON = 0;

    private final EngineType type;
    private final ContainerData data;
    private final @Nullable EngineBlockEntity be;

    public EngineMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readEnum(EngineType.class));
    }

    private EngineMenu(int id, Inventory inv, EngineType type) {
        this(id, inv, type, new SimpleContainer(type.slots()), new SimpleContainerData(EngineBlockEntity.DATA), null);
    }

    EngineMenu(int id, Inventory inv, EngineBlockEntity be, ContainerData data) {
        this(id, inv, be.type(), be.items(), data, be);
    }

    private EngineMenu(int id, Inventory inv, EngineType type, Container items, ContainerData data,
            @Nullable EngineBlockEntity be) {
        super(TorsionMenus.ENGINE.get(), id);
        checkContainerSize(items, type.slots());
        checkContainerDataCount(data, EngineBlockEntity.DATA);
        this.type = type;
        this.data = data;
        this.be = be;
        for (int i = 0; i < type.slots(); i++) {
            int slot = i;
            addSlot(new Slot(items, i, slotX(type, i), SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return fits(type, slot, stack);
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BURNER_BUTTON || data.get(EngineBlockEntity.BURNER) == 0) {
            return false;
        }
        if (be instanceof GasTurbineBlockEntity turbine) {
            turbine.switchBurner();
        }
        return true;
    }

    public static int slotX(EngineType type, int i) {
        return type.slots() == 2 ? 62 + 36 * i : 80;
    }

    /** Whether {@code stack} goes in slot {@code i} of an engine of {@code type}. */
    public static boolean fits(EngineType type, int i, ItemStack stack) {
        return switch (type) {
            case STEAM -> stack.is(Items.WATER_BUCKET);
            case GASOLINE -> stack.is(TorsionItems.ETHANOL_CRYSTALS.get());
            case AC -> MagnetizerBlockEntity.core(stack);
            case PERFORMANCE -> i == 0 ? stack.is(TorsionItems.ETHANOL_CRYSTALS.get())
                    : PerformanceEngineBlockEntity.additive(stack) > 0;
            default -> false;
        };
    }

    public EngineType type() {
        return type;
    }

    public int get(int i) {
        return data.get(i);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        int n = type.slots();
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < n
                ? moveItemStackTo(stack, n, slots.size(), true)
                : moveItemStackTo(stack, 0, n, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || !be.isRemoved()
                && player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) <= 64;
    }
}
