package dev.lifesociety;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class LifeSocietyMod implements ModInitializer {
    @Override
    public void onInitialize() {
        GenderData.init();
        PayloadTypeRegistry.serverboundPlay().register(ChooseGenderPayload.TYPE, ChooseGenderPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ChooseGenderPayload.TYPE, (payload, context) -> {
            // Первый выбор принимается один раз; смена настроек появится в меню персонажа.
            if (context.player().getAttached(GenderData.FEMALE) == null) {
                context.player().setAttached(GenderData.FEMALE, payload.female());
            }
        });
    }
}
