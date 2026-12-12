/*
 * Geometry of the spinning parts: full rods and the short ends that stick
 * out of machine housings. Both are built along +Y and rotated into place.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.transmission.FlywheelMaterial;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.Identifier;

final class ShaftModels {
    static final ModelLayerLocation ROD = layer("rod");
    static final ModelLayerLocation THIN_ROD = layer("thin_rod");
    static final ModelLayerLocation STUB = layer("stub");
    static final ModelLayerLocation DISC = layer("disc");
    static final ModelLayerLocation ROTOR = layer("rotor");
    static final ModelLayerLocation PADDLES = layer("paddles");
    static final ModelLayerLocation HUB = layer("hub");
    static final ModelLayerLocation STRAP = layer("strap");

    private ShaftModels() {
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(Torsion.id(name), "main");
    }

    static Identifier texture(ShaftMaterial m) {
        return Torsion.id("textures/entity/shaft/" + m.getSerializedName() + ".png");
    }

    static Identifier texture(FlywheelMaterial m) {
        return Torsion.id("textures/entity/flywheel/" + m.getSerializedName() + ".png");
    }

    static LayerDefinition rod() {
        return single(CubeListBuilder.create().addBox(-2, -8, -2, 4, 16, 4));
    }

    /* Narrower so the second path of a cross shaft does not z-fight the first */
    static LayerDefinition thinRod() {
        return single(CubeListBuilder.create().addBox(-1.5F, -8, -1.5F, 3, 16, 3));
    }

    /* Sits against the +Y face; housings start 2 px in, so 3 px stays visible past them */
    static LayerDefinition stub() {
        return single(CubeListBuilder.create().addBox(-2, 5, -2, 4, 3, 4));
    }

    /* A flywheel rotor 12 px across and 4 thick, roughly round from three boxes */
    static LayerDefinition disc() {
        return single(CubeListBuilder.create()
                .addBox(-6, -2, -3, 12, 4, 6)
                .addBox(-3, -2, -6, 6, 4, 12)
                .addBox(-5, -2, -5, 10, 4, 10));
    }

    /* Wind rotor just past the +Y face: a hub and four blades sweeping 3 blocks across */
    static LayerDefinition rotor() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3, 8, -3, 6, 3, 6)
                .texOffs(0, 16).addBox(-1.5F, 9, 3, 3, 1, 21)
                .texOffs(0, 16).addBox(-1.5F, 9, -24, 3, 1, 21)
                .texOffs(0, 40).addBox(3, 9, -1.5F, 21, 1, 3)
                .texOffs(0, 40).addBox(-24, 9, -1.5F, 21, 1, 3), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /* Paddle wheel around the block's centre: four paddles 10 px wide reaching a block out each way */
    static LayerDefinition paddles() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1, -5, 7, 2, 10, 17)
                .texOffs(0, 0).addBox(-1, -5, -24, 2, 10, 17)
                .texOffs(0, 32).addBox(7, -5, -1, 17, 10, 2)
                .texOffs(0, 32).addBox(-24, -5, -1, 17, 10, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /* Half a rod, from the centre out to the +Y face */
    static LayerDefinition hub() {
        return single(CubeListBuilder.create().addBox(-2, 0, -2, 4, 8, 4));
    }

    /* One block of belt along +Y, 4 px wide on X and 1 px thick on Z, stretched to length */
    static LayerDefinition strap() {
        return single(CubeListBuilder.create().addBox(-2, 0, -0.5F, 4, 16, 1));
    }

    private static LayerDefinition single(CubeListBuilder cubes) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }
}
