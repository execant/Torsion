/*
 * A block with more to tell a power gauge than the power through it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import java.util.function.Consumer;

import net.minecraft.network.chat.Component;

public interface Gauged {
    /** Its own lines, given after the power and temperature. */
    void gauge(Consumer<Component> out);
}
