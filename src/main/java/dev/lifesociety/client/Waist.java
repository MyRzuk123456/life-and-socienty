package dev.lifesociety.client;

import dev.lifesociety.Look;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;

/** Единое правило: когда обычный торс заменяется торсом с талией. */
public final class Waist {
    public static int of(HumanoidRenderState state) {
        if (state.isInvisible || !state.chestEquipment.isEmpty()) return 0;
        if (state instanceof AvatarRenderState avatar) return avatar.isSpectator ? 0 : Looks.of(avatar.id).waist();
        if (state instanceof ResidentRenderer.State npc && npc.female && !npc.child) {
            Look look = npc.look;
            return look == null ? 0 : look.waist();
        }
        return 0;
    }
}
