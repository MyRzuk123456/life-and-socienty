package dev.lifesociety.client;

import dev.lifesociety.GenderData;
import dev.lifesociety.Look;
import dev.lifesociety.net.ActionPayload;
import dev.lifesociety.net.LookPayload;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Панель справа, персонаж виден спереди и меняется сразу. */
public final class CharacterScreen extends Screen {
    private static final String[] BUILD = {"стройное", "обычное", "крепкое"};
    private static final String[] STATURE = {"низкий", "обычный", "высокий"};
    private static final int W = 150;
    private boolean female;
    private Look look;
    private CameraType previous;

    public CharacterScreen() {
        super(Component.literal("Настройки внешности"));
        var player = Minecraft.getInstance().player;
        female = Boolean.TRUE.equals(player.getAttached(GenderData.FEMALE));
        Long code = player.getAttached(GenderData.LOOK);
        look = code == null ? Look.defaults(female) : Look.unpack(code);
    }

    /** Без затемнения и размытия, чтобы персонажа было видно. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {}

    @Override
    protected void init() {
        var options = Minecraft.getInstance().options;
        if (previous == null) {
            previous = options.getCameraType();
            options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
        int x = width - W - 8;
        int y = Math.max(2, height / 2 - 123);
        addRenderableWidget(new StringWidget(x, y, W, 12, title, font));
        y += 14;
        button(x, y, "Пол: " + (female ? "женский" : "мужской"), () -> {
            female = !female;
            look = new Look(female ? 50 : 0, 0, 0, 0, 5, look.build(), look.stature(), 0);
        });
        if (female) {
            slider(x, y += 21, v -> "Размер груди: " + v + "%", 0, 100, look.size(),
                    v -> set(v, look.separation(), look.lift(), look.depth(), look.rotation()));
            slider(x, y += 21, v -> "Разделение: " + v, -10, 10, look.separation(),
                    v -> set(look.size(), v, look.lift(), look.depth(), look.rotation()));
            slider(x, y += 21, v -> "Высота: " + v, -10, 10, look.lift(),
                    v -> set(look.size(), look.separation(), v, look.depth(), look.rotation()));
            slider(x, y += 21, v -> "Глубина: " + v, -10, 10, look.depth(),
                    v -> set(look.size(), look.separation(), look.lift(), v, look.rotation()));
            slider(x, y += 21, v -> "Поворот: " + v + "°", 0, 30, look.rotation(),
                    v -> set(look.size(), look.separation(), look.lift(), look.depth(), v));
            slider(x, y += 21, v -> "Талия: " + (v == 0 ? "обычная" : "уже на " + v), 0, 10, look.waist(), v -> {
                look = new Look(look.size(), look.separation(), look.lift(), look.depth(), look.rotation(),
                        look.build(), look.stature(), v);
                send();
            });
        }
        button(x, y += 21, "Телосложение: " + BUILD[look.build()], () -> look = new Look(look.size(),
                look.separation(), look.lift(), look.depth(), look.rotation(), (look.build() + 1) % 3, look.stature(), look.waist()));
        button(x, y += 21, "Рост: " + STATURE[look.stature()], () -> look = new Look(look.size(),
                look.separation(), look.lift(), look.depth(), look.rotation(), look.build(), (look.stature() + 1) % 3, look.waist()));
        addRenderableWidget(Button.builder(Component.literal("Семья"),
                        b -> ClientPlayNetworking.send(new ActionPayload(-1, ActionPayload.FAMILY)))
                .bounds(x, y += 21, W, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(x, y + 21, W, 20).build());
    }

    @Override
    public void removed() {
        if (previous != null) Minecraft.getInstance().options.setCameraType(previous);
        previous = null;
    }

    private void set(int size, int separation, int lift, int depth, int rotation) {
        look = new Look(size, separation, lift, depth, rotation, look.build(), look.stature(), look.waist());
        send();
    }

    private void send() { ClientPlayNetworking.send(new LookPayload(female, look.pack())); }

    private void button(int x, int y, String label, Runnable change) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            change.run();
            send();
            rebuildWidgets();
        }).bounds(x, y, W, 20).build());
    }

    private void slider(int x, int y, IntFunction<String> label, int min, int max, int start, IntConsumer apply) {
        addRenderableWidget(new AbstractSliderButton(x, y, W, 20, Component.literal(label.apply(start)),
                (start - min) / (double) (max - min)) {
            private int current = start;

            private int number() { return min + (int) Math.round(value * (max - min)); }

            @Override protected void updateMessage() { setMessage(Component.literal(label.apply(number()))); }

            @Override protected void applyValue() {
                if (number() == current) return;
                current = number();
                apply.accept(current);
            }
        });
    }
}
