/*
 * Client scene of pipes feeding engines and a gearbox, and a pump drawing a pool
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import dev.execant.torsion.decor.DecorativeTankBlock;
import dev.execant.torsion.decor.DecorativeTankItem;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.logistics.ItemCannonBlockEntity;
import dev.execant.torsion.logistics.ItemFilterBlockEntity;
import dev.execant.torsion.logistics.SortingBlock;
import dev.execant.torsion.logistics.ScalableChestBlock;
import dev.execant.torsion.logistics.ScalableChestBlockEntity;
import dev.execant.torsion.logistics.ScalableChestMenu;
import dev.execant.torsion.logistics.SortingBlockEntity;
import dev.execant.torsion.logistics.VacuumBlockEntity;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.piping.BucketFillerBlockEntity;
import dev.execant.torsion.piping.PipePumpBlock;
import dev.execant.torsion.piping.PumpBlock;
import dev.execant.torsion.piping.PumpBlockEntity;
import dev.execant.torsion.piping.ReservoirBlock;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

final class PipingScenes {
    private static final int Y = -60;
    private static final int Z = 102;
    private static final BlockPos STEAM = new BlockPos(3, Y + 2, Z);
    private static final BlockPos TURBINE = new BlockPos(7, Y + 2, Z);
    private static final BlockPos GEARBOX = new BlockPos(11, Y + 1, Z);
    private static final BlockPos PUMP = new BlockPos(2, Y + 1, Z - 6);
    private static final BlockPos TANKS = new BlockPos(7, Y, Z - 8);
    private static final BlockPos FITTINGS = new BlockPos(11, Y, Z - 8);
    private static final BlockPos DECOR = new BlockPos(20, Y, Z + 4);

    private PipingScenes() {
    }

    static void add(Script s) {
        s.command("fill -2 " + Y + " " + (Z - 10) + " 14 " + (Y + 6) + " " + (Z + 6) + " air")
                .server(PipingScenes::build)
                .after(100)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.serverNote(level -> "steam engine water: " + ((EngineBlockEntity) level.getBlockEntity(STEAM)).water()
                + ", turbine fuel: " + ((EngineBlockEntity) level.getBlockEntity(TURBINE)).fuel()
                + ", gearbox lubricant: " + ((GearboxBlockEntity) level.getBlockEntity(GEARBOX)).lubricant()
                + ", pump: " + ((PumpBlockEntity) level.getBlockEntity(PUMP)).amount()
                + ", reservoir: " + ((ReservoirBlockEntity) level.getBlockEntity(PUMP.north(4))).amount());
        s.look(9.5, Y + 3.5, Z + 4.5, 140, 30).shot("m6_pipes");
        s.look(GEARBOX.getX() + 2.5, Y + 3, GEARBOX.getZ() + 2.5, 135, 25).shot("m6_hose");
        s.look(PUMP.getX() + 4.5, Y + 4, PUMP.getZ() + 3.5, 130, 35).shot("m6_pump");
        s.look(TANKS.getX() + 1.5, Y + 4.5, TANKS.getZ() + 4.5, 160, 45).shot("m6_reservoirs");
        s.look(PUMP.getX() + 1.5, Y + 5, PUMP.getZ() - 2, 180, 70).shot("m6_pumped_reservoirs");
        s.look(FITTINGS.getX() + 2.5, Y + 2.5, FITTINGS.getZ() + 3.5, 180, 30).shot("m6_fittings");
        s.look(FITTINGS.getX() + 3.5, Y - 0.6, FITTINGS.getZ() + 2.5, 180, 12).shot("m6_pipe_windows");
        s.look(DECOR.getX() + 5.5, Y, DECOR.getZ() + 6, 180, 15).shot("m6_decorative_tanks");
        s.look(DECOR.getX() + 12.5, Y - 0.6, DECOR.getZ() + 2.8, 180, 0).shot("m6_decorative_tank_items");
        s.look(FITTINGS.getX() + 5.5, Y + 3, FITTINGS.getZ() + 5.5, 135, 35).shot("m6_pipe_pump");
        BlockPos filler = FITTINGS.south(6).east(2);
        s.server(level -> MaterialScenes.player(level).openMenu((BucketFillerBlockEntity) level
                .getBlockEntity(filler))).after(40).shot("m6_bucket_filler_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        BlockPos spill = filler.east(5);
        s.look(spill.getX() + 3.5, Y + 2, spill.getZ() + 3.5, 135, 40).after(60).shot("m6_spiller");
        BlockPos chute = spill.east(5);
        s.look(chute.getX() + 0.5, Y + 3, chute.getZ() + 3.5, 180, 45).shot("m6_spillway");
        BlockPos sorter = chute.east(4);
        s.look(sorter.getX() + 2.5, Y + 3, sorter.getZ() + 3.5, 145, 35).shot("m6_sorting_machine");
        s.server(level -> MaterialScenes.player(level).openMenu((SortingBlockEntity) level
                .getBlockEntity(sorter))).after(30).shot("m6_sorting_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu((ItemFilterBlockEntity) level
                .getBlockEntity(sorter.east(4)))).after(30).shot("m6_item_filter_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        BlockPos vac = sorter.east(8);
        s.look(vac.getX() + 0.5, Y + 3, vac.getZ() + 3.5, 180, 40).shot("m6_vacuum");
        s.server(level -> MaterialScenes.player(level).openMenu((VacuumBlockEntity) level
                .getBlockEntity(vac))).after(60).shot("m6_vacuum_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        BlockPos chest = vac.east(11);
        s.look(chest.getX() + 2, Y + 2, chest.getZ() + 3.5, 160, 25).shot("m6_scalable_chest");
        s.server(level -> MaterialScenes.player(level).openMenu((ScalableChestBlockEntity) level
                .getBlockEntity(chest))).after(30).shot("m6_scalable_chest_screen");
        s.server(level -> {
            Player p = MaterialScenes.player(level);
            p.containerMenu.clickMenuButton(p, ScalableChestMenu.NEXT_BUTTON);
            p.containerMenu.broadcastChanges();
        }).after(10).shot("m6_scalable_chest_page_2");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        BlockPos refresher = vac.east(15);
        s.server(level -> {
            level.removeBlock(vac.west(), false);
            scatter(level, refresher);
        });
        s.look(refresher.getX() + 0.5, Y + 2.5, refresher.getZ() + 5, 180, 25).after(40).shot("m6_item_refresher");
        BlockPos cannon = vac.east(4);
        s.look(cannon.getX() + 2, Y + 2.5, cannon.getZ() + 3.5, 180, 30).shot("m6_item_cannons");
        s.server(level -> MaterialScenes.player(level).openMenu((ItemCannonBlockEntity) level
                .getBlockEntity(cannon))).after(30).shot("m6_item_cannon_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
    }

    /* A pump over a pool of water three wide, its pipe running north */
    private static void pump(ServerLevel level) {
        for (int x = -1; x <= 3; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean rim = Math.abs(x - 1) == 2 || Math.abs(z) == 2;
                level.setBlockAndUpdate(PUMP.below().offset(x, 0, z),
                        rim ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.WATER.defaultBlockState());
            }
        }
        ProcessingScenes.engine(level, PUMP.west());
        level.setBlockAndUpdate(PUMP, TorsionBlocks.PUMP.get().defaultBlockState()
                .setValue(PumpBlock.FACING, Direction.WEST));
        for (int i = 1; i <= 3; i++) {
            level.setBlockAndUpdate(PUMP.north(i), TorsionBlocks.PIPE.get().defaultBlockState());
        }
        for (int i = 0; i < 3; i++) {
            level.setBlockAndUpdate(PUMP.north(4).east(i), TorsionBlocks.RESERVOIR.get().defaultBlockState());
        }
        reservoir(level, TANKS, Fluids.LAVA, 40_000, false);
        reservoir(level, TANKS.east(), TorsionFluids.LIQUID_NITROGEN.source().get(), 20_000, false);
        reservoir(level, TANKS.east(2), TorsionFluids.LUBRICANT.source().get(), 50_000, true);
        reservoir(level, TANKS.south(), TorsionFluids.JET_FUEL.source().get(), 30_000, false);
        reservoir(level, TANKS.south().east(), TorsionFluids.JET_FUEL.source().get(), 10_000, false);
        fittings(level);
        decorativeTanks(level);
    }

    private static void decorativeTank(ServerLevel level, BlockPos pos, Fluid fluid, BooleanProperty... settings) {
        BlockState state = TorsionBlocks.DECORATIVE_TANK.get().defaultBlockState();
        for (BooleanProperty p : settings) {
            state = state.setValue(p, true);
        }
        level.setBlockAndUpdate(pos, state);
        ItemStack stack = new ItemStack(TorsionItems.DECORATIVE_TANK.get());
        FuelHolder.fill(stack, fluid, DecorativeTankItem.FILL);
        level.getBlockEntity(pos).applyComponentsFromItemStack(stack);
    }

    /* A block of water three wide and two high, then lava, clear untinted water, a resistant tank and a lit one */
    private static void decorativeTanks(ServerLevel level) {
        for (int x = 0; x < 3; x++) {
            decorativeTank(level, DECOR.east(x), Fluids.WATER);
            decorativeTank(level, DECOR.east(x).above(), Fluids.WATER);
        }
        decorativeTank(level, DECOR.east(4), Fluids.LAVA);
        decorativeTank(level, DECOR.east(6), Fluids.WATER, DecorativeTankBlock.CLEAR, DecorativeTankBlock.UNTINTED);
        decorativeTank(level, DECOR.east(8), TorsionFluids.ETHANOL.source().get(), DecorativeTankBlock.RESISTANT);
        decorativeTank(level, DECOR.east(10), Fluids.EMPTY, DecorativeTankBlock.GLOWING);
        BlockPos post = DECOR.east(12);
        level.setBlockAndUpdate(post, Blocks.POLISHED_ANDESITE.defaultBlockState());
        level.setBlockAndUpdate(post.above(), Blocks.POLISHED_ANDESITE.defaultBlockState());
        ItemStack plain = new ItemStack(TorsionItems.DECORATIVE_TANK.get());
        ItemStack resistant = plain.copy();
        resistant.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY
                .with(DecorativeTankBlock.CLEAR, true).with(DecorativeTankBlock.RESISTANT, true));
        for (ItemStack shown : new ItemStack[] {plain, resistant}) {
            ItemFrame frame = new ItemFrame(level, shown == plain ? post.south() : post.above().south(),
                    Direction.SOUTH);
            frame.setItem(shown);
            level.addFreshEntity(frame);
        }
    }

    /* A reservoir drawn by a suction pipe into a run past a valve, a bypass and a separator */
    private static void fittings(ServerLevel level) {
        reservoir(level, FITTINGS.above(), Fluids.WATER, 30_000, false);
        Block[] run = {TorsionBlocks.SUCTION_PIPE.get(), TorsionBlocks.PIPE.get(), TorsionBlocks.VALVE_PIPE.get(),
            TorsionBlocks.PIPE.get(), TorsionBlocks.BYPASS_PIPE.get(), TorsionBlocks.PIPE.get(),
            TorsionBlocks.SEPARATOR_PIPE.get()};
        for (int i = 0; i < run.length; i++) {
            level.setBlockAndUpdate(FITTINGS.east(i), run[i].defaultBlockState());
        }
        level.setBlockAndUpdate(FITTINGS.east(2).north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(FITTINGS.east(6).below(), TorsionBlocks.PIPE.get().defaultBlockState());
        BlockPos pump = FITTINGS.south(3).east(2);
        ProcessingScenes.engine(level, pump.west(2));
        level.setBlockAndUpdate(pump.west(), TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(pump, TorsionBlocks.PIPE_PUMP.get().defaultBlockState()
                .setValue(PipePumpBlock.FACING, Direction.SOUTH));
        run(level, TorsionBlocks.PIPE.get(), Fluids.WATER, 8000, pump.north(), pump.north(2));
        run(level, TorsionBlocks.PIPE.get(), Fluids.WATER, 1, pump.south(), pump.south(2));
        bucketFiller(level, pump.south(3));
        spiller(level, pump.south(3).east(5));
        spillway(level, pump.south(3).east(10));
        sorter(level, pump.south(3).east(14));
        itemFilter(level, pump.south(3).east(18));
        vacuum(level, pump.south(3).east(22));
        BlockPos cannon = pump.south(3).east(26);
        level.setBlockAndUpdate(cannon, TorsionBlocks.ITEM_CANNON.get().defaultBlockState());
        level.setBlockAndUpdate(cannon.east(3), TorsionBlocks.ITEM_CANNON.get().defaultBlockState());
        ItemCannonBlockEntity be = (ItemCannonBlockEntity) level.getBlockEntity(cannon);
        be.aim(level.dimension(), cannon.east(3));
        be.setItem(0, new ItemStack(Items.ARROW, 32));
        be.setItem(1, new ItemStack(Items.TORCH, 16));
        BlockPos chest = pump.south(3).east(33);
        ProcessingScenes.engine(level, chest.west());
        level.setBlockAndUpdate(chest, TorsionBlocks.SCALABLE_CHEST.get().defaultBlockState()
                .setValue(ScalableChestBlock.FACING, Direction.WEST));
        ScalableChestBlockEntity box = (ScalableChestBlockEntity) level.getBlockEntity(chest);
        Item[] stock = {Items.IRON_INGOT, Items.COAL, Items.REDSTONE, Items.OAK_LOG, Items.COBBLESTONE, Items.GLASS};
        for (int i = 0; i < 40; i++) {
            box.setItem(i * 7 % 60, new ItemStack(stock[i % stock.length], 1 + i * 13 % 64));
        }
        BlockPos refresher = pump.south(3).east(37);
        ProcessingScenes.engine(level, refresher.west());
        level.setBlockAndUpdate(refresher, TorsionBlocks.ITEM_REFRESHER.get().defaultBlockState());
    }

    /* Loose items in a ring round the refresher, once the vacuum nearby has stopped */
    private static void scatter(ServerLevel level, BlockPos pos) {
        Item[] stock = {Items.IRON_INGOT, Items.COAL, Items.REDSTONE, Items.OAK_LOG, Items.COBBLESTONE, Items.GLASS};
        for (int i = 0; i < 12; i++) {
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5 + 2.5 * Math.cos(i * 0.52), pos.getY() + 0.2,
                    pos.getZ() + 0.5 + 2.5 * Math.sin(i * 0.52), new ItemStack(stock[i % stock.length]), 0, 0, 0));
        }
    }

    /* Turned from its west, with loose items scattered around it to draw in */
    private static void vacuum(ServerLevel level, BlockPos pos) {
        ProcessingScenes.engine(level, pos.west());
        level.setBlockAndUpdate(pos, TorsionBlocks.VACUUM.get().defaultBlockState());
        Item[] loose = {Items.COBBLESTONE, Items.WHEAT_SEEDS, Items.BONE, Items.STRING, Items.ROTTEN_FLESH};
        for (int i = 0; i < 20; i++) {
            double a = i * 0.9;
            double r = 3 + i % 4;
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5 + r * Math.cos(a), pos.getY() + 0.2,
                    pos.getZ() + 0.5 + r * Math.sin(a), new ItemStack(loose[i % loose.length], 1 + i % 3)));
        }
        ExperienceOrb.award(level, Vec3.atCenterOf(pos.south(4)), 40);
    }

    /* Turned from its west, an oak log as its template and a named log blacklisted */
    private static void itemFilter(ServerLevel level, BlockPos pos) {
        ProcessingScenes.engine(level, pos.west());
        level.setBlockAndUpdate(pos, TorsionBlocks.ITEM_FILTER.get().defaultBlockState());
        ItemFilterBlockEntity be = (ItemFilterBlockEntity) level.getBlockEntity(pos);
        be.setItem(ItemFilterBlockEntity.TEMPLATE, new ItemStack(Items.OAK_LOG));
        be.setItem(ItemFilterBlockEntity.BUFFER, new ItemStack(Items.OAK_LOG, 12));
        be.setItem(ItemFilterBlockEntity.BLACKLIST, new ItemStack(Items.STRIPPED_OAK_LOG));
        be.cycle(ItemFilterBlockEntity.COMPONENTS);
        be.cycle(ItemFilterBlockEntity.COMPONENTS);
        be.cycle(ItemFilterBlockEntity.TAG_RULES + 1);
    }

    /* Shaft to the west, a chest of mixed blocks above and a chest at each side it sorts to */
    private static void sorter(ServerLevel level, BlockPos pos) {
        ProcessingScenes.engine(level, pos.west());
        level.setBlockAndUpdate(pos, TorsionBlocks.SORTING.get().defaultBlockState()
                .setValue(SortingBlock.FACING, Direction.WEST));
        SortingBlockEntity be = (SortingBlockEntity) level.getBlockEntity(pos);
        be.setFilter(0, new ItemStack(Items.COBBLESTONE));
        be.setFilter(1, new ItemStack(Items.GRAVEL));
        be.setFilter(SortingBlockEntity.ROW, new ItemStack(Items.DIRT));
        be.setFilter(2 * SortingBlockEntity.ROW, new ItemStack(Items.SAND));
        for (Direction d : new Direction[] {Direction.UP, Direction.SOUTH, Direction.EAST, Direction.NORTH}) {
            level.setBlockAndUpdate(pos.relative(d), Blocks.CHEST.defaultBlockState());
        }
        ChestBlockEntity above = (ChestBlockEntity) level.getBlockEntity(pos.above());
        Item[] mix = {Items.COBBLESTONE, Items.DIRT, Items.SAND, Items.GRAVEL};
        for (int i = 0; i < 12; i++) {
            above.setItem(i, new ItemStack(mix[i % mix.length], 64));
        }
    }

    /* At the south edge of a pond five across, sunk into the ground */
    private static void spillway(ServerLevel level, BlockPos pos) {
        BlockPos end = pos.below();
        for (BlockPos p : BlockPos.betweenClosed(end.offset(-2, 0, -5), end.offset(2, 0, -1))) {
            level.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
        }
        level.setBlockAndUpdate(end, TorsionBlocks.SPILLWAY.get().defaultBlockState());
    }

    /* Over a pit dug three across and two deep, fed water from above */
    private static void spiller(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, -1, 1))) {
            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(pos, TorsionBlocks.SPILLER.get().defaultBlockState());
        ProcessingScenes.engine(level, pos.west());
        run(level, TorsionBlocks.PIPE.get(), Fluids.WATER, 8000, pos.above(), pos.above(2));
    }

    /* Turned from the gearbox's twin to its west, fed water through a pipe to its east */
    private static void bucketFiller(ServerLevel level, BlockPos pos) {
        ProcessingScenes.engine(level, pos.west(2));
        level.setBlockAndUpdate(pos.west(), TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(pos, TorsionBlocks.BUCKET_FILLER.get().defaultBlockState());
        run(level, TorsionBlocks.PIPE.get(), Fluids.WATER, 8000, pos.east());
        BucketFillerBlockEntity be = (BucketFillerBlockEntity) level.getBlockEntity(pos);
        be.setItem(0, new ItemStack(Items.BUCKET, 16));
        be.setItem(1, new ItemStack(Items.BUCKET, 4));
    }

    private static void reservoir(ServerLevel level, BlockPos pos, Fluid fluid, int amount, boolean covered) {
        level.setBlockAndUpdate(pos, TorsionBlocks.RESERVOIR.get().defaultBlockState()
                .setValue(ReservoirBlock.COVERED, covered));
        ((ReservoirBlockEntity) level.getBlockEntity(pos)).fill(fluid, amount);
    }

    private static void run(ServerLevel level, Block block, Fluid fluid, int amount, BlockPos... path) {
        for (BlockPos pos : path) {
            level.setBlockAndUpdate(pos, block.defaultBlockState());
        }
        ((FluidPipeBlockEntity) level.getBlockEntity(path[0])).fill(fluid, amount);
    }

    private static void build(ServerLevel level) {
        pump(level);
        level.setBlockAndUpdate(STEAM.below(2), Blocks.NETHERRACK.defaultBlockState());
        level.setBlockAndUpdate(STEAM.below(), Blocks.FIRE.defaultBlockState());
        level.setBlockAndUpdate(STEAM, TorsionBlocks.STEAM_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        run(level, TorsionBlocks.PIPE.get(), Fluids.WATER, 40_000, STEAM.west(2).south(2), STEAM.west(2).south(),
                STEAM.west(2), STEAM.west());
        level.setBlockAndUpdate(TURBINE, TorsionBlocks.MICROTURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        run(level, TorsionBlocks.FUEL_LINE.get(), TorsionFluids.JET_FUEL.source().get(), 40_000,
                TURBINE.below().west(2).south(), TURBINE.below().west(2), TURBINE.below().west(), TURBINE.below());
        level.setBlockAndUpdate(GEARBOX, TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        run(level, TorsionBlocks.HOSE.get(), TorsionFluids.LUBRICANT.source().get(), 20_000,
                GEARBOX.north().above(2), GEARBOX.north().above(), GEARBOX.north());
        run(level, TorsionBlocks.BEDROCK_PIPE.get(), Fluids.LAVA, 4000,
                GEARBOX.south(2), GEARBOX.south(2).west(), GEARBOX.south(2).west(2));
    }
}
