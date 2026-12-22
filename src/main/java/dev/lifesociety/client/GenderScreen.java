package dev.lifesociety.client;

import dev.lifesociety.ChooseGenderPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class GenderScreen extends Screen {
    public GenderScreen() {
        super(Component.translatable("screen.lifesociety.gender"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 100;
        int top = height / 2 - 40;
        addRenderableWidget(new StringWidget(left, top, 200, 20, title, font));
        addChoice(left, top + 28, "gender.lifesociety.male", false);
        addChoice(left, top + 52, "gender.lifesociety.female", true);
    }

    private void addChoice(int x, int y, String key, boolean female) {
        addRenderableWidget(Button.builder(Component.translatable(key), button -> {
            ClientPlayNetworking.send(new ChooseGenderPayload(female));
            Minecraft.getInstance().gui.setScreen(null);
        }).bounds(x, y, 200, 20).build());
    }
}
