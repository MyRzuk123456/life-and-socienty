package dev.lifesociety.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lifesociety.Look;
import dev.lifesociety.client.Looks;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Рост и телосложение меняют только картинку: хитбокс и характеристики прежние. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarScaleMixin {
    @Inject(method = "scale(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
            at = @At("TAIL"))
    private void lifesociety$scale(AvatarRenderState state, PoseStack pose, CallbackInfo info) {
        Look look = Looks.of(state.id);
        float height = 1 + (look.stature() - 1) * 0.05F;
        float width = height * (1 + (look.build() - 1) * 0.08F);
        pose.scale(width, height, width);
    }
}
