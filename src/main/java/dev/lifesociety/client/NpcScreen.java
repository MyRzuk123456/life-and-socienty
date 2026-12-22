package dev.lifesociety.client;

import dev.lifesociety.net.ActionPayload;
import dev.lifesociety.net.OpenMenuPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Компактное меню: сведения о персонаже сверху, действия в две колонки. */
public final class NpcScreen extends Screen {
    private static final String[] ACTIONS =
            {"Поздороваться", "Поговорить", "Познакомиться", "Комплимент", "Подарить", "Погулять"};
    private static final String[] NEXT = {"", "Стать знакомыми", "Предложить дружбу",
            "Признаться в симпатии", "Предложить отношения", "Сделать предложение"};
    private final OpenMenuPayload data;

    public NpcScreen(OpenMenuPayload data) {
        super(Component.literal("Житель"));
        this.data = data;
    }

    @Override
    protected void init() {
        int left = width / 2 - 155;
        int y = Math.max(4, height / 2 - 118);
        for (String line : (data.info() + "\n" + data.reply()).split("\n")) {
            addRenderableWidget(new StringWidget(left, y, 310, 10, Component.literal(line), font));
            y += 11;
        }
        y += 4;
        int i = 0;
        for (; i < ACTIONS.length; i++) add(left, y, i, ACTIONS[i], i);
        if (data.next() > 0) add(left, y, i++, NEXT[data.next()], ActionPayload.ADVANCE);
        // Симпатия, пара, супруги: ступени 3-5.
        if (data.stage() >= 3) add(left, y, i++, "Расстаться", ActionPayload.BREAK_UP);
        if (data.stage() == 5) add(left, y, i++, "Завести ребёнка", ActionPayload.CHILD);
        add(left, y, i++, "Торговать", ActionPayload.TRADE);
        add(left, y, i++, "Переехать сюда", ActionPayload.MOVE);
        add(left, y, i, "Семья", ActionPayload.FAMILY);
    }

    private void add(int left, int top, int index, String label, int code) {
        addRenderableWidget(Button.builder(Component.literal(label),
                        b -> ClientPlayNetworking.send(new ActionPayload(data.entityId(), code)))
                .bounds(left + (index % 2) * 157, top + (index / 2) * 22, 153, 20).build());
    }
}
