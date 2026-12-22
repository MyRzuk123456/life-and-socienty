package dev.lifesociety.client;

import dev.lifesociety.ChooseGenderPayload;
import dev.lifesociety.GenderData;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class LifeSocietyClient implements ClientModInitializer {
    private int ticksInWorld;

    @Override
    public void onInitializeClient() {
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
