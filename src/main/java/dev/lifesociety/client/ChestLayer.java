package dev.lifesociety.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Косметическая деталь торса, окрашенная скином. Под нагрудником не рисуется. */
public final class ChestLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    public interface Source<S> {
        int size(S state);
        Identifier texture(S state);
    }

    private static final class Box extends Model<HumanoidRenderState> {
        Box(ModelPart root) { super(root, RenderTypes::entityCutout); }
    }

    private final Box box;
    private final Source<S> source;

    public ChestLayer(RenderLayerParent<S, M> parent, Source<S> source) {
        super(parent);
        this.source = source;
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("chest",
                CubeListBuilder.create().texOffs(19, 21).addBox(-4, 1.5F, -3, 8, 4, 1), PartPose.ZERO);
        box = new Box(LayerDefinition.create(mesh, 64, 64).bakeRoot());
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        int size = source.size(state);
        if (size <= 0 || state.isInvisible || !state.chestEquipment.isEmpty()) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0, 0, -2 / 16F);
        pose.scale(1, 1, 0.5F * size + 0.1F);
        pose.translate(0, 0, 2 / 16F);
        renderColoredCutoutModel(box, source.texture(state), pose, collector, light, state, -1, 0);
        pose.popPose();
    }
}
