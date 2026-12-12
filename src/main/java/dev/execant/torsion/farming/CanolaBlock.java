/*
 * Canola: a crop of ten stages on moist farmland whose seeds press into
 * lubricant
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import java.util.List;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CanolaBlock extends VegetationBlock implements BonemealableBlock {
    public static final MapCodec<CanolaBlock> CODEC = simpleCodec(CanolaBlock::new);

    public static final int GROWN = 9;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, GROWN);
    private static final VoxelShape[] SHAPES = Block.boxes(GROWN,
            age -> Block.column(16, 0, Math.max(2, 16.0 * age / GROWN)));
    /* Light it needs to live, and to grow */
    private static final int LIVING_LIGHT = 6;
    private static final int GROWING_LIGHT = 9;

    public CanolaBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<CanolaBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(AGE)];
    }

    /** Farmland that is not dry. */
    public static boolean soil(BlockGetter level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return s.getBlock() instanceof FarmlandBlock && s.getValue(FarmlandBlock.MOISTURE) > 0;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return (level.getRawBrightness(pos, 0) >= LIVING_LIGHT || level.canSeeSky(pos)) && soil(level, pos.below());
    }

    /* Glass or a slab above stops it; a full opaque block does not, as it keeps the light out anyway */
    private static boolean canGrow(ServerLevel level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        boolean roofed = !above.isSolidRender() && !above.getCollisionShape(level, pos.above()).isEmpty();
        return level.getRawBrightness(pos, 0) >= GROWING_LIGHT && soil(level, pos.below()) && !roofed;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
        } else if (state.getValue(AGE) < GROWN && canGrow(level, pos) && random.nextInt(3) == 0) {
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(AGE) < GROWN;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int age = Math.min(GROWN, state.getValue(AGE) + 1 + random.nextInt(4));
        level.setBlock(pos, state.setValue(AGE, age), Block.UPDATE_CLIENTS);
    }

    /** Seeds a grown plant drops with {@code fortune}. */
    static int harvest(int fortune, RandomSource r) {
        int n = Math.max(fortune * 2, (1 + r.nextInt(2)) * (2 + r.nextInt(8) + r.nextInt(5)));
        if (fortune > 0) {
            n = Math.max(n, (int) (n * r.nextDouble() * (1 + fortune)));
        }
        return n;
    }

    /* A seed back until it is grown; drops are worked out here, not in a loot table */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        int n = 1;
        if (state.getValue(AGE) == GROWN) {
            var fortune = params.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.FORTUNE);
            int level = params.getOptionalParameter(LootContextParams.TOOL) instanceof ItemStack tool
                    ? tool.getEnchantmentLevel(fortune) : 0;
            n = harvest(level, params.getLevel().getRandom());
        }
        return List.of(new ItemStack(TorsionItems.CANOLA_SEEDS.get(), n));
    }
}
