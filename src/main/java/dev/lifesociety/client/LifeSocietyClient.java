package dev.lifesociety.client;

import dev.lifesociety.ChooseGenderPayload;
import dev.lifesociety.GenderData;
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
