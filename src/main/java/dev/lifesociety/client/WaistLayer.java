package dev.lifesociety.client;

import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Торс из 12 слоёв по одному пикселю: средние слои уже, текстура берётся из скина построчно. */
public final class WaistLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    private static final float[] PROFILE = {0, 0, 0, 0.2F, 0.45F, 0.75F, 1, 1, 0.8F, 0.5F, 0.2F, 0};

    private static final class Torso extends Model<HumanoidRenderState> {
        Torso(ModelPart root) { super(root, RenderTypes::entityCutout); }
    }

    /** Модели готовятся заранее: отрисовка отложенная, менять общую модель на лету нельзя. */
    private final Torso[] skin = new Torso[11];
    private final Torso[] jacket = new Torso[11];
    private final java.util.function.Function<S, Identifier> texture;

    public WaistLayer(RenderLayerParent<S, M> parent, java.util.function.Function<S, Identifier> texture) {
        super(parent);
        this.texture = texture;
        for (int waist = 1; waist <= 10; waist++) {
            skin[waist] = torso(waist, 16, 0);
            jacket[waist] = torso(waist, 32, 0.25F);
        }
    }

    private static Torso torso(int waist, int v, float grow) {
        MeshDefinition mesh = new MeshDefinition();
        for (int row = 0; row < 12; row++) {
            mesh.getRoot().addOrReplaceChild("row" + row, CubeListBuilder.create().texOffs(16, v + row)
                    .addBox(-4, 0, -2, 8, 1, 4, new CubeDeformation(grow, 0, grow)), PartPose.offset(0, row, 0));
        }
        ModelPart root = LayerDefinition.create(mesh, 64, 64).bakeRoot();
        for (int row = 0; row < 12; row++) {
            float pinch = waist / 10F * PROFILE[row];
            ModelPart part = root.getChild("row" + row);
            part.xScale = 1 - 0.3F * pinch;
            part.zScale = 1 - 0.15F * pinch;
        }
        return new Torso(root);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        int waist = Waist.of(state);
        if (waist <= 0) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        renderColoredCutoutModel(skin[waist], texture.apply(state), pose, collector, light, state, -1, 0);
        if (!(state instanceof AvatarRenderState avatar) || avatar.showJacket) {
            renderColoredCutoutModel(jacket[waist], texture.apply(state), pose, collector, light, state, -1, 1);
        }
        pose.popPose();
    }
}
