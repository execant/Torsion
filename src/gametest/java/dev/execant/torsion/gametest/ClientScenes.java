/*
 * Scripted client run: builds scenes in a fresh flat world and photographs them
 *
 * Only active with -Dtorsion.scenes=<report file>, which the clientScenes run
 * sets. Screenshots land in run/screenshots under each scene's name, facts
 * that need no picture go to the report, and the game quits at the end.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import dev.execant.torsion.Torsion;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWWindowFocusCallback;

@EventBusSubscriber(modid = Torsion.MODID, value = Dist.CLIENT)
public final class ClientScenes {
    private static final String WORLD = "torsion-scenes";
    private static final @Nullable String REPORT = System.getProperty("torsion.scenes");

    private static boolean unfocused;
    private static boolean worldRequested;
    private static @Nullable Script script;

    private ClientScenes() {
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (REPORT == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!unfocused) {
            unfocused = true;
            leaveTheMouse(mc);
        }
        if (!worldRequested) {
            if (mc.gui.overlay() == null && mc.gui.screen() != null) {
                worldRequested = true;
                createWorld(mc);
            }
            return;
        }
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (script == null) {
            mc.getTutorial().setStep(TutorialSteps.NONE);
            script = scripts();
        }
        if (script.tick(mc)) {
            write(script.report());
            mc.stop();
        }
    }

    /*
     * Someone may be using the machine while the scenes run: the game only grabs and centres the mouse while
     * its window has focus, so tell it the window never does, and ignore what GLFW says later
     */
    private static void leaveTheMouse(Minecraft mc) {
        long handle = mc.getWindow().handle();
        GLFWWindowFocusCallback game = GLFW.glfwSetWindowFocusCallback(handle, (window, focused) -> {
        });
        if (game != null) {
            game.invoke(handle, false);
        }
        mc.mouseHandler.releaseMouse();
        mc.options.pauseOnLostFocus = false;
    }

    /* TORSION_SCENES=m2 (a list of milestones) runs only those scenes */
    private static Script scripts() {
        String only = System.getenv("TORSION_SCENES");
        Script s = new Script().after(60)
                .command("gamerule minecraft:advance_time false")
                .command("time set noon")
                .command("weather clear");
        if (only == null || only.contains("m1")) {
            PowerScenes.add(s);
        }
        if (only == null || only.contains("m2")) {
            MaterialScenes.add(s);
        }
        if (only == null || only.contains("m3")) {
            TransmissionScenes.add(s);
        }
        if (only == null || only.contains("m4")) {
            EngineScenes.add(s);
            FarmingScenes.add(s);
        }
        if (only == null || only.contains("m5")) {
            ProcessingScenes.add(s);
        }
        if (only == null || only.contains("m6")) {
            PipingScenes.add(s);
        }
        if (only == null || only.contains("m7")) {
            WorldScenes.add(s);
        }
        if (only == null || only.contains("m8")) {
            DefenceScenes.add(s);
        }
        if (only == null || only.contains("m9")) {
            GearScenes.add(s);
        }
        /* An empty last step, so the wait holds and late server notes reach the report */
        return s.after(40).client(mc -> { });
    }

    private static void createWorld(Minecraft mc) {
        LevelStorageSource source = mc.getLevelSource();
        try {
            if (source.levelExists(WORLD)) {
                try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                    access.deleteLevel();
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT,
                true, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0, false, false),
                r -> r.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value()
                        .createWorldDimensions(),
                mc.gui.screen());
    }

    private static void write(List<String> report) {
        try {
            Files.write(Path.of(REPORT), report);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
