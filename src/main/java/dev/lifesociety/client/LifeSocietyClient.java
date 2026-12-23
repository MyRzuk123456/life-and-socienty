package dev.lifesociety.client;

import dev.lifesociety.ChooseGenderPayload;
import com.mojang.blaze3d.platform.InputConstants;
import dev.lifesociety.GenderData;
import dev.lifesociety.Look;
import dev.lifesociety.net.FamilyPayload;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import dev.lifesociety.net.OpenMenuPayload;
import dev.lifesociety.world.ModEntities;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class LifeSocietyClient implements ClientModInitializer {
    private int ticksInWorld;

    @Override
    public void onInitializeClient() {
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.lifesociety.menu", InputConstants.KEY_K, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                if (client.player != null) client.gui.setScreen(new CharacterScreen());
            }
        });
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) {
                helper.register(new WaistLayer<>(avatar, (AvatarRenderState state) -> state.skin.body().texturePath()));
                helper.register(new ChestLayer<>(avatar, new ChestLayer.Source<AvatarRenderState>() {
                    @Override public Look look(AvatarRenderState state) { return Looks.of(state.id); }
                    @Override public Identifier texture(AvatarRenderState state) { return state.skin.body().texturePath(); }
                }));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(FamilyPayload.TYPE,
                (payload, context) -> context.client().gui.setScreen(new FamilyScreen(payload.tree())));
        EntityRenderers.register(ModEntities.RESIDENT, ResidentRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(OpenMenuPayload.TYPE,
                (payload, context) -> context.client().gui.setScreen(new NpcScreen(payload)));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                ticksInWorld = 0;
                return;
            }
            // Ждём две секунды, чтобы сервер успел прислать сохранённое значение.
            if (ticksInWorld < 40 && ++ticksInWorld == 40
                    && client.player.getAttached(GenderData.FEMALE) == null
                    && ClientPlayNetworking.canSend(ChooseGenderPayload.TYPE)) {
                client.gui.setScreen(new GenderScreen());
            }
        });
    }
}
