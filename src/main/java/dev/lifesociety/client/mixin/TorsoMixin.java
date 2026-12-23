package dev.lifesociety.client.mixin;

import dev.lifesociety.client.Waist;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Прячет обычный торс, когда его рисует WaistLayer. Модели брони (без куртки) не трогаются. */
@Mixin(HumanoidModel.class)
public abstract class TorsoMixin {
    @Shadow @Final public ModelPart body;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void lifesociety$torso(HumanoidRenderState state, CallbackInfo info) {
        if (!body.hasChild("jacket")) return;
        boolean replaced = Waist.of(state) > 0;
        body.skipDraw = replaced;
        body.getChild("jacket").skipDraw = replaced;
    }
}
