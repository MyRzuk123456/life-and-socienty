package dev.lifesociety.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Семейное дерево: поколения сверху вниз. */
public final class FamilyScreen extends Screen {
    private final String tree;

    public FamilyScreen(String tree) {
        super(Component.literal("Семейное дерево"));
        this.tree = tree;
    }

    @Override
    protected void init() {
        int y = Math.max(4, height / 2 - 90);
        line(title.getString(), y);
        y += 20;
        String[] rows = tree.split("\n");
        for (int i = 0; i < rows.length; i++) {
            line(rows[i], y);
            if (i < rows.length - 1) line("│", y + 12);
            y += 26;
        }
        addRenderableWidget(Button.builder(Component.literal("Закрыть"),
                b -> Minecraft.getInstance().gui.setScreen(null)).bounds(width / 2 - 60, y + 4, 120, 20).build());
    }

    private void line(String text, int y) {
        Component component = Component.literal(text);
        int w = Math.min(width - 8, font.width(component));
        addRenderableWidget(new StringWidget((width - w) / 2, y, w, 10, component, font));
    }
}
