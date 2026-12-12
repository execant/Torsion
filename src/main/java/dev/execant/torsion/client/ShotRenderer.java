/*
 * Turret shot renderer: a short streak along its flight. Every tenth
 * gatling round is a longer glowing tracer; freeze gun shots glow pale
 * blue, flak is a dark slug and railgun shots a white-hot bolt.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.execant.torsion.defence.FlakShot;
import dev.execant.torsion.defence.FreezeShot;
import dev.execant.torsion.defence.RailgunShot;
import dev.execant.torsion.defence.TurretShot;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

final class ShotRenderer<T extends TurretShot> extends EntityRenderer<T, ShotRenderer.State> {
    private static final int TRACER_EVERY = 10;
    private static final int ROUND_COLOUR = 0xC0D8C8A0;
    private static final int TRACER_GLOW = 0x90FF7010;
    private static final int TRACER_CORE = 0xF0FFE080;
    private static final int FROST_GLOW = 0x9060B0FF;
    private static final int FROST_CORE = 0xF0E8F4FF;
    private static final int FLAK_COLOUR = 0xE0484440;
    private static final int RAIL_GLOW = 0x8040C0FF;
    private static final int RAIL_CORE = 0xFFF4FAFF;

    enum Look {
        ROUND, TRACER, FROST, FLAK, RAIL
    }

    static final class State extends EntityRenderState {
        Vec3 velocity = Vec3.ZERO;
        Look look = Look.ROUND;
    }

    ShotRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T shot, State state, float partialTicks) {
        super.extractRenderState(shot, state, partialTicks);
        state.velocity = shot.getDeltaMovement();
        state.look = shot instanceof FreezeShot ? Look.FROST
                : shot instanceof FlakShot ? Look.FLAK
                : shot instanceof RailgunShot ? Look.RAIL
                : shot.getId() % TRACER_EVERY == 0 ? Look.TRACER : Look.ROUND;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        super.submit(state, pose, out, camera);
        if (state.velocity.lengthSqr() == 0) {
            return;
        }
        Vec3 along = state.velocity.normalize();
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buf) -> {
            switch (state.look) {
                case ROUND -> BeamRenderer.rod(buf, p, along.scale(-0.4), Vec3.ZERO, 0.025F, ROUND_COLOUR);
                case TRACER -> {
                    BeamRenderer.rod(buf, p, along.scale(-0.75), Vec3.ZERO, 0.07F, TRACER_GLOW);
                    BeamRenderer.rod(buf, p, along.scale(-0.75), Vec3.ZERO, 0.03F, TRACER_CORE);
                }
                case FLAK -> BeamRenderer.rod(buf, p, along.scale(-1.5), Vec3.ZERO, 0.08F, FLAK_COLOUR);
                case RAIL -> {
                    BeamRenderer.rod(buf, p, along.scale(-4), Vec3.ZERO, 0.16F, RAIL_GLOW);
                    BeamRenderer.rod(buf, p, along.scale(-4), Vec3.ZERO, 0.06F, RAIL_CORE);
                }
                case FROST -> {
                    BeamRenderer.rod(buf, p, along.scale(-1.2), Vec3.ZERO, 0.1F, FROST_GLOW);
                    BeamRenderer.rod(buf, p, along.scale(-1.2), Vec3.ZERO, 0.04F, FROST_CORE);
                }
            }
        });
    }
}
