package it.mcmistery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.mcmistery.EntityWither4;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Due teste grandi al centro e due piccole ai lati, spalle allargate. */
public class Wither4Model extends EntityModel<EntityWither4> {
    private final ModelPart spalle, costole, coda;
    private final ModelPart[] teste = new ModelPart[4];

    public Wither4Model(ModelPart root) {
        spalle = root.getChild("spalle");
        costole = root.getChild("costole");
        coda = root.getChild("coda");
        for (int i = 0; i < 4; i++) teste[i] = root.getChild("testa" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("spalle", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-10.0F, 3.9F, -0.5F, 20.0F, 3.0F, 3.0F), PartPose.ZERO);
        root.addOrReplaceChild("costole", CubeListBuilder.create()
                .texOffs(0, 22).addBox(0.0F, 0.0F, 0.0F, 3.0F, 10.0F, 3.0F)
                .texOffs(24, 22).addBox(-4.0F, 1.5F, 0.5F, 11.0F, 2.0F, 2.0F)
                .texOffs(24, 22).addBox(-4.0F, 4.0F, 0.5F, 11.0F, 2.0F, 2.0F)
                .texOffs(24, 22).addBox(-4.0F, 6.5F, 0.5F, 11.0F, 2.0F, 2.0F),
                PartPose.offset(-2.0F, 6.9F, -0.5F));
        root.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(12, 22)
                .addBox(0.0F, 0.0F, 0.0F, 3.0F, 6.0F, 3.0F), PartPose.offset(-2.0F, 6.9F, -0.5F));

        // teste esterne piccole (texture a 32,0) e centrali grandi (texture a 0,0), inclinate
        CubeListBuilder piccola = CubeListBuilder.create().texOffs(32, 0)
                .addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.6F));
        CubeListBuilder grande = CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.35F));
        root.addOrReplaceChild("testa0", piccola, PartPose.offset(-12.0F, 2.5F, 0.0F));
        root.addOrReplaceChild("testa1", grande, PartPose.offsetAndRotation(-4.0F, 0.5F, -0.5F, 0.0F, 0.0F, -0.17F));
        root.addOrReplaceChild("testa2", grande, PartPose.offsetAndRotation(4.0F, 0.5F, -0.5F, 0.0F, 0.0F, 0.17F));
        root.addOrReplaceChild("testa3", piccola, PartPose.offset(12.0F, 2.5F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(EntityWither4 e, float limb, float amount, float age, float yaw, float pitch) {
        for (ModelPart t : teste) {
            t.yRot = yaw * ((float) Math.PI / 180F);
            t.xRot = pitch * ((float) Math.PI / 180F);
        }
        float onda = Mth.cos(age * 0.1F);
        costole.xRot = (0.065F + 0.05F * onda) * (float) Math.PI;
        coda.setPos(-2.0F, 6.9F + Mth.cos(costole.xRot) * 10.0F, -0.5F + Mth.sin(costole.xRot) * 10.0F);
        coda.xRot = (0.265F + 0.1F * onda) * (float) Math.PI;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, float r, float g, float b, float a) {
        spalle.render(ps, vc, light, overlay, r, g, b, a);
        costole.render(ps, vc, light, overlay, r, g, b, a);
        coda.render(ps, vc, light, overlay, r, g, b, a);
        for (ModelPart t : teste) t.render(ps, vc, light, overlay, r, g, b, a);
    }
}
