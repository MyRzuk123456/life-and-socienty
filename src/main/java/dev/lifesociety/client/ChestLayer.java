package dev.lifesociety.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lifesociety.Look;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Две косметические детали торса с текстурой скина и его верхнего слоя. Под нагрудником не видны. */
public final class ChestLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    public interface Source<S> {
        /** null — рисовать нечего. */
        Look look(S state);
        Identifier texture(S state);
    }

    private static final class Half extends Model<HumanoidRenderState> {
        Half(ModelPart root) { super(root, RenderTypes::entityCutout); }
    }

    private final Half right;
    private final Half left;
    private final Source<S> source;

    public ChestLayer(RenderLayerParent<S, M> parent, Source<S> source) {
        super(parent);
        this.source = source;
        right = half(16);
        left = half(20);
    }

    /** u подобрано так, чтобы передняя грань брала свою половину торса скина. */
    private static Half half(int u) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("skin",
                CubeListBuilder.create().texOffs(u, 18).addBox(-2, 0, -4, 4, 4, 4), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("jacket",
                CubeListBuilder.create().texOffs(u, 34).addBox(-2, 0, -4, 4, 4, 4, new CubeDeformation(0.2F)),
                PartPose.ZERO);
        return new Half(LayerDefinition.create(mesh, 64, 64).bakeRoot());
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        Look look = source.look(state);
        if (look == null || look.size() <= 0 || state.isInvisible || !state.chestEquipment.isEmpty()) return;
        half(pose, collector, light, state, look, right, -1);
        half(pose, collector, light, state, look, left, 1);
    }

    private void half(PoseStack pose, SubmitNodeCollector collector, int light, S state, Look look, Half model, int side) {
        float amount = look.size() / 100F;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(side * (2 + look.separation() * 0.1F) / 16F, (2 - look.lift() * 0.2F) / 16F,
                (-2 - look.depth() * 0.1F) / 16F);
        pose.mulPose(Axis.YP.rotationDegrees(-side * look.rotation()));
        pose.mulPose(Axis.XP.rotationDegrees(-10 * amount));
        pose.scale(1, 0.8F + 0.3F * amount, 0.8F * amount);
        renderColoredCutoutModel(model, source.texture(state), pose, collector, light, state, -1, 0);
        pose.popPose();
    }
}
