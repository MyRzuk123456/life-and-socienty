package dev.lifesociety.client;

import dev.lifesociety.GenderData;
import dev.lifesociety.Look;
import dev.lifesociety.net.ActionPayload;
import dev.lifesociety.net.LookPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Меню персонажа: пол, внешность, семья. */
public final class CharacterScreen extends Screen {
    private static final String[] CHEST = {"нет", "малый", "средний", "большой"};
    private static final String[] BUILD = {"стройное", "обычное", "крепкое"};
    private static final String[] HEIGHT = {"низкий", "обычный", "высокий"};
    private boolean female;
    private Look look;

    public CharacterScreen() {
        super(Component.literal("Персонаж"));
        var player = Minecraft.getInstance().player;
        female = Boolean.TRUE.equals(player.getAttached(GenderData.FEMALE));
        Integer code = player.getAttached(GenderData.LOOK);
        look = code == null ? Look.defaults(female) : Look.unpack(code);
    }

    @Override
    protected void init() {
        int left = width / 2 - 100;
        int y = Math.max(4, height / 2 - 80);
        addRenderableWidget(new StringWidget(left, y, 200, 12, title, font));
        button(left, y += 18, "Пол: " + (female ? "женский" : "мужской"), () -> {
            female = !female;
            look = new Look(female ? 2 : 0, look.build(), look.height());
        });
        if (female) button(left, y += 22, "Размер груди: " + CHEST[look.chest()],
                () -> look = new Look((look.chest() + 1) % 4, look.build(), look.height()));
        button(left, y += 22, "Телосложение: " + BUILD[look.build()],
                () -> look = new Look(look.chest(), (look.build() + 1) % 3, look.height()));
        button(left, y += 22, "Рост: " + HEIGHT[look.height()],
                () -> look = new Look(look.chest(), look.build(), (look.height() + 1) % 3));
        addRenderableWidget(Button.builder(Component.literal("Семья"),
                        b -> ClientPlayNetworking.send(new ActionPayload(-1, ActionPayload.FAMILY)))
                .bounds(left, y += 28, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"),
                b -> Minecraft.getInstance().gui.setScreen(null)).bounds(left, y + 22, 200, 20).build());
    }

    private void button(int x, int y, String label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            change.run();
            ClientPlayNetworking.send(new LookPayload(female, look.pack()));
            rebuildWidgets();
        }).bounds(x, y, 200, 20).build());
    }
}
