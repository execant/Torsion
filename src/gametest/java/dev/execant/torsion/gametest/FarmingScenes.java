/*
 * Client scene of canola at every stage
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import dev.execant.torsion.farming.CanolaBlock;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.solar.SolarTowerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.material.Fluids;

final class FarmingScenes {
    private static final int Y = -60;
    private static final int Z = 132;
    /* Foot of a six-block tower in a seven by seven field of mirrors */
    private static final BlockPos TOWER = new BlockPos(30, Y, Z);

    private FarmingScenes() {
    }

    static void add(Script s) {
        s.command("fill -2 " + Y + " " + (Z - 4) + " 34 " + (Y + 8) + " " + (Z + 6) + " air")
                .server(FarmingScenes::build)
                .after(60)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.look(4.5, Y + 2.5, Z + 4, 180, 25).shot("m4_canola");
        s.server(FarmingScenes::solar).after(120);
        s.serverNote(level -> "solar tower: " + ((SolarTowerBlockEntity) level.getBlockEntity(TOWER)).output());
        s.look(TOWER.getX() + 7.5, Y + 7, TOWER.getZ() + 7.5, 135, 30).shot("m4_solar_plant");
        /* Late in the day the mirrors lean west, toward the low sun, to throw it back on the tower */
        s.command("time set 11000").after(200).shot("m4_solar_plant_evening");
        s.command("time set noon");
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
    }

    private static void solar(ServerLevel level) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (x != 0 || z != 0) {
                    level.setBlockAndUpdate(TOWER.offset(x, 0, z),
                            TorsionBlocks.SOLAR_MIRROR.get().defaultBlockState());
                }
            }
        }
        for (int y = 0; y < 6; y++) {
            level.setBlockAndUpdate(TOWER.above(y), TorsionBlocks.SOLAR_TOWER.get().defaultBlockState());
        }
        level.setBlockAndUpdate(TOWER.above(6), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(TOWER.above(6))).fill(Fluids.WATER, 80_000);
    }

    /* A row of farmland watered from a channel behind it, a plant of each age on it */
    private static void build(ServerLevel level) {
        for (int age = 0; age <= CanolaBlock.GROWN; age++) {
            BlockPos soil = new BlockPos(age, Y - 1, Z);
            level.setBlockAndUpdate(soil.north(), Blocks.WATER.defaultBlockState());
            level.setBlockAndUpdate(soil, Blocks.FARMLAND.defaultBlockState()
                    .setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
            level.setBlockAndUpdate(soil.above(), TorsionBlocks.CANOLA.get().defaultBlockState()
                    .setValue(CanolaBlock.AGE, age));
        }
    }
}
