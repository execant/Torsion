/*
 * Crafting pattern menu: a grid of ghost items written into the held
 * pattern as they change, with what they make beside it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.registry.TorsionMenus;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;

public final class PatternMenu extends AbstractContainerMenu {
    public static final int MODE_BUTTON = 0;
    /** Menu index of the result preview, after the grid. */
    public static final int RESULT = CraftingPattern.SIZE;
    /* Buttons 1 to 6 move the input limit by these */
    private static final int[] STEPS = {1, -1, 16, -16, 64, -64};

    private final SimpleContainer grid = new SimpleContainer(CraftingPattern.SIZE);
    private final Container result = new SimpleContainer(1);
    private final Player player;
    private final InteractionHand hand;

    public PatternMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readEnum(InteractionHand.class));
    }

    public PatternMenu(int id, Inventory inv, InteractionHand hand) {
        super(TorsionMenus.CRAFTING_PATTERN.get(), id);
        this.player = inv.player;
        this.hand = hand;
        CraftingPattern p = pattern();
        for (int i = 0; i < CraftingPattern.SIZE; i++) {
            grid.setItem(i, p.items().get(i));
            addSlot(new Ghost(grid, i, 30 + i % 3 * 18, 17 + i / 3 * 18));
        }
        result.setItem(0, p.result());
        addSlot(new Ghost(result, 0, 124, 35));
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, 9 + r * 9 + c, 8 + c * 18, 84 + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            boolean held = hand == InteractionHand.MAIN_HAND && c == inv.getSelectedSlot();
            addSlot(held ? new Ghost(inv, c, 8 + c * 18, 142) : new Slot(inv, c, 8 + c * 18, 142));
        }
    }

    public CraftingPattern pattern() {
        return CraftingPattern.of(player.getItemInHand(hand));
    }

    /* A click on the grid puts one of the carried item there, or clears the slot with an empty hand */
    @Override
    public void clicked(int slot, int button, ContainerInput input, Player who) {
        if (slot >= 0 && slot < RESULT) {
            grid.setItem(slot, getCarried().copyWithCount(1));
            save(pattern().mode(), pattern().limit());
        } else if (slot != RESULT) {
            super.clicked(slot, button, input, who);
        }
    }

    @Override
    public boolean clickMenuButton(Player who, int id) {
        CraftingPattern p = pattern();
        if (id == MODE_BUTTON) {
            grid.clearContent();
            save(p.mode().next(), p.limit());
            return true;
        }
        if (id < 1 || id > STEPS.length) {
            return false;
        }
        int step = STEPS[id - 1];
        if (step > 1 && p.limit() == 1) {
            step--;
        }
        save(p.mode(), Math.clamp(p.limit() + step, 1, CraftingPattern.MAX_LIMIT));
        return true;
    }

    private void save(CraftingPattern.Mode mode, int limit) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        var items = grid.getItems();
        ItemStack out = CraftingPattern.result(mode, level, items);
        result.setItem(0, out);
        player.getItemInHand(hand).set(TorsionComponents.CRAFTING_PATTERN.get(), new CraftingPattern(mode, limit,
                ItemContainerContents.fromItems(items),
                out.isEmpty() ? Optional.empty() : Optional.of(ItemStackTemplate.fromNonEmptyStack(out))));
    }

    @Override
    public ItemStack quickMoveStack(Player who, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player who) {
        return who.getItemInHand(hand).is(TorsionItems.CRAFTING_PATTERN.get());
    }

    private static final class Ghost extends Slot {
        Ghost(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player who) {
            return false;
        }
    }
}
