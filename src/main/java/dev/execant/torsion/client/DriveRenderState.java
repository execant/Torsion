/*
 * Spinning parts of one block, captured for the render thread
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

public final class DriveRenderState extends BlockEntityRenderState {
    enum Shape {
        ROD,
        THIN_ROD,
        STUB,
        DISC,
        ROTOR,
        PADDLES
    }

    /**
     * One spinning part. Rods lie along {@code face}'s axis; stubs sit on
     * {@code face}. All parts turn about the positive end of their axis.
     */
    record Part(Shape shape, Direction face, float degrees, Identifier texture) {
    }

    final List<Part> parts = new ArrayList<>();
}
