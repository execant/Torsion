/*
 * A timed list of client and server actions for a scripted client run
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

final class Script {
    private record Step(int delay, Consumer<Minecraft> action) {
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    /* Written from both the client and the integrated server thread */
    private final List<String> report = Collections.synchronizedList(new ArrayList<>());
    private int delay;
    private int wait;

    Script after(int ticks) {
        delay += ticks;
        return this;
    }

    Script client(Consumer<Minecraft> action) {
        steps.add(new Step(delay, action));
        delay = 0;
        return this;
    }

    Script server(Consumer<ServerLevel> action) {
        return client(mc -> {
            MinecraftServer server = mc.getSingleplayerServer();
            server.execute(() -> action.accept(server.overworld()));
        });
    }

    Script command(String cmd) {
        return server(level -> {
            MinecraftServer server = level.getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), cmd);
        });
    }

    /* Long enough for the chunks around the new position to be meshed */
    Script look(double x, double y, double z, float yaw, float pitch) {
        return command(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch))
                .after(40);
    }

    /* Toasts are cleared a few frames ahead so they are gone from the picture */
    Script shot(String name) {
        return client(mc -> mc.gui.toastManager().clear())
                .after(3)
                .client(mc -> Screenshot.grab(mc.gameDirectory, name + ".png",
                        mc.gameRenderer.mainRenderTarget(), 1, msg -> {}));
    }

    Script note(Function<Minecraft, String> line) {
        return client(mc -> report.add(line.apply(mc)));
    }

    Script serverNote(Function<ServerLevel, String> line) {
        return server(level -> report.add(line.apply(level)));
    }

    /* Runs whatever is due; true once every step has run */
    boolean tick(Minecraft mc) {
        while (!steps.isEmpty()) {
            if (wait < steps.peek().delay()) {
                wait++;
                return false;
            }
            wait = 0;
            steps.poll().action().accept(mc);
        }
        return true;
    }

    List<String> report() {
        synchronized (report) {
            return List.copyOf(report);
        }
    }
}
