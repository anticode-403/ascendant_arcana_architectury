package me.anticode.ascendant_arcana.client.model.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.anticode.ascendant_arcana.AscendantArcana;
import me.anticode.ascendant_arcana.entity.WhirlpoolEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

public class WhirlpoolModel extends EntityModel<WhirlpoolEntity> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(AscendantArcana.MOD_ID, "whirlpool"), "main");
    public final ModelPart singularity;
    public final ModelPart ring;
    public final ModelPart outline;

    public WhirlpoolModel(ModelPart root) {
        this.singularity = root.getChild("singularity");
        this.ring = root.getChild("ring");
        this.outline = root.getChild("outline");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition singularity = partdefinition.addOrReplaceChild("singularity", CubeListBuilder.create().texOffs(0, 12).addBox(-3.0F, -6.0F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0, 7F, 0));
        PartDefinition outline = partdefinition.addOrReplaceChild("outline", CubeListBuilder.create().texOffs(64, 16).addBox(3.0F, 0.0F, 3.0F, -6.0F, -6.0F, -6.0F, new CubeDeformation(-0.5F)), PartPose.offset(0.0F, 7.0F, 0.0F));

        PartDefinition ring = partdefinition.addOrReplaceChild("ring", CubeListBuilder.create().texOffs(-12, 12).addBox(-6.0F, 0.0F, -6.0F, 12.0F, 0.0F, 12.0F, new CubeDeformation(0.0F), 0.5F, 0.5F), PartPose.offset(0.0F, 3.5F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int i, int j, int k) {
        singularity.render(poseStack, vertexConsumer, i, j, k);
    }

    @Override
    public void setupAnim(WhirlpoolEntity entity, float f, float g, float h, float i, float j) {

    }
}