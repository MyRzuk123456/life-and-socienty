package dev.lifesociety;

import dev.lifesociety.net.Menu;
import dev.lifesociety.world.LifeCommands;
import dev.lifesociety.world.ModEntities;
import dev.lifesociety.world.Natural;
import dev.lifesociety.world.World;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class LifeSocietyMod implements ModInitializer {
    @Override
    public void onInitialize() {
        GenderData.init();
        ModEntities.init();
        World.init();
        Natural.init();
        Menu.init();
        LifeCommands.init();
        PayloadTypeRegistry.serverboundPlay().register(ChooseGenderPayload.TYPE, ChooseGenderPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ChooseGenderPayload.TYPE, (payload, context) -> {
            // Первый выбор принимается один раз; смена настроек появится в меню персонажа.
            if (context.player().getAttached(GenderData.FEMALE) == null) {
                context.player().setAttached(GenderData.FEMALE, payload.female());
            }
        });
    }
}
