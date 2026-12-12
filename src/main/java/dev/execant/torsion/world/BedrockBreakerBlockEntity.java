/*
 * Bedrock breaker: with great torque behind it, it grinds through bedrock
 * a sixteenth at a time and takes it out as dust, clearing whatever else
 * lies in the way first
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class BedrockBreakerBlockEntity extends DriveBlockEntity
        implements Cycled, MachineContainer, MenuProvider {
    static final int MIN_TORQUE = 16384;
    static final long MIN_POWER = 4194304;
    static final Duration DURATION = new Duration(600, 30);
    /** Dust from each block of bedrock. */
    public static final int DUST = 2;

    private static final int[] NO_SLOTS = {};

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    /* Blocks out to the head: it works its way along through anything soft */
    private int step = 1;
    private int progress;

    public BedrockBreakerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BEDROCK_BREAKER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(BedrockBreakerBlock.FACING);
    }

    public BlockPos head() {
        return worldPosition.relative(facing(), step);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (in.power() < MIN_POWER || in.torque() < MIN_TORQUE) {
            return;
        }
        if (++progress < DURATION.ticks(in.omega())) {
            return;
        }
        progress = 0;
        BlockPos head = head();
        if (!room() || !level.isLoaded(head) || head.getY() <= level.getMinY() || head.getY() > level.getMaxY()) {
            return;
        }
        grind(level, head);
        setChanged();
    }

    private boolean room() {
        ItemStack s = items.getFirst();
        return s.isEmpty() || s.is(TorsionItems.BEDROCK_DUST.get()) && s.getCount() + DUST <= s.getMaxStackSize();
    }

    private void grind(ServerLevel level, BlockPos head) {
        BlockState state = level.getBlockState(head);
        level.sendParticles(ParticleTypes.CRIT, head.getX() + 0.5, head.getY() + 0.5, head.getZ() + 0.5, 8, 0.4,
                0.4, 0.4, 0.1);
        if (state.is(Blocks.BEDROCK)) {
            level.setBlockAndUpdate(head, TorsionBlocks.BEDROCK_SLICE.get().defaultBlockState()
                    .setValue(BedrockSliceBlock.FACING, facing().getOpposite()));
            level.playSound(null, head, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.5F, 0.8F);
        } else if (state.is(TorsionBlocks.BEDROCK_SLICE.get())) {
            int stage = state.getValue(BedrockSliceBlock.STAGE);
            if (stage < 15) {
                level.setBlockAndUpdate(head, state.setValue(BedrockSliceBlock.STAGE, stage + 1));
                level.playSound(null, head, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.5F, 0.8F);
                return;
            }
            level.removeBlock(head, false);
            level.playSound(null, head, SoundEvents.BLAZE_HURT, SoundSource.BLOCKS, 0.5F, 0.8F);
            store(level, new ItemStack(TorsionItems.BEDROCK_DUST.get(), DUST));
            advance(level);
        } else if (state.isAir() || state.canBeReplaced()) {
            advance(level);
        } else if (state.getDestroySpeed(level, head) >= 0) {
            level.destroyBlock(head, false);
            advance(level);
        }
    }

    /* Up to the first thing that is not soft, but never more than a block further than before */
    private void advance(ServerLevel level) {
        int max = step + 1;
        for (int i = 1; i < max; i++) {
            BlockState s = level.getBlockState(worldPosition.relative(facing(), i));
            if (!s.isAir() && !s.canBeReplaced()) {
                step = i;
                return;
            }
        }
        step = max;
    }

    /* Into a neighbouring inventory if one takes it, else its own slot, else on the ground */
    private void store(ServerLevel level, ItemStack dust) {
        for (Direction d : Direction.values()) {
            ResourceHandler<ItemResource> to = level.getCapability(Capabilities.Item.BLOCK, worldPosition.relative(d),
                    d.getOpposite());
            if (to == null) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int n = to.insert(ItemResource.of(dust), dust.getCount(), tx);
                tx.commit();
                dust.shrink(n);
            }
            if (dust.isEmpty()) {
                return;
            }
        }
        ItemStack held = items.getFirst();
        if (held.isEmpty()) {
            items.set(0, dust);
            return;
        }
        int n = Math.min(dust.getCount(), held.getMaxStackSize() - held.getCount());
        held.grow(n);
        dust.shrink(n);
        if (!dust.isEmpty()) {
            double y = facing() == Direction.UP ? worldPosition.getY() - 0.25 : worldPosition.getY() + 1.25;
            level.addFreshEntity(new ItemEntity(level, worldPosition.getX() + 0.5, y, worldPosition.getZ() + 0.5,
                    dust));
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing().getOpposite() ? 1 : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return NO_SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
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
        return new BedrockBreakerMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("step", step);
        out.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        step = Math.max(1, in.getIntOr("step", 1));
        progress = Math.max(0, in.getIntOr("progress", 0));
    }
}
