package ru.rnc.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import ru.rnc.Net;
import ru.rnc.Role;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ChooseScreen extends Screen {
    private boolean races = true;
    private Role selected = Role.HUMAN;

    public ChooseScreen() { super(Component.literal("Кем ты станешь?")); }

    private int left() { return width / 2 - 160; }

    private List<Role> shown() {
        return Arrays.stream(Role.values()).filter(r -> r.race == races).toList();
    }

    private static ResourceLocation portrait(Role r) {
        return ResourceLocation.fromNamespaceAndPath("rnc",
                "textures/gui/" + r.name().toLowerCase(Locale.ROOT) + ".png");
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private void tab(boolean value) {
        races = value;
        selected = shown().get(0);
        rebuildWidgets();
    }

    @Override
    protected void init() {
        button(races ? "> Расы <" : "Расы", left(), 26, 158, () -> tab(true));
        button(races ? "Классы" : "> Классы <", left() + 162, 26, 158, () -> tab(false));
        int y = 52;
        for (Role r : shown()) {
            button(r.title, left() + 22, y, 118, () -> selected = r);
            y += 22;
        }
        button("Выбрать", left() + 190, 182, 90, () -> {
            ClientPlayNetworking.send(new Net.Act(0, selected.ordinal()));
            minecraft.setScreen(null);
        });
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        int x = left();
        g.fill(x - 6, 6, x + 326, 210, 0xE0151018);
        g.renderOutline(x - 6, 6, 332, 204, 0xFFC9A227);
        g.fill(x + 146, 52, x + 320, 204, 0xFF241C2C);
        g.renderOutline(x + 146, 52, 174, 152, 0xFF6B5420);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = left(), y = 54;
        g.drawCenteredString(font, title, width / 2, 13, 0xFFD966);
        for (Role r : shown()) {
            g.blit(portrait(r), x, y - 2, 20, 20, 0, 0, 48, 48, 48, 48);
            y += 22;
        }
        g.renderOutline(x + 153, 57, 50, 50, 0xFFC9A227);
        g.blit(portrait(selected), x + 154, 58, 0, 0, 48, 48, 48, 48);
        g.drawWordWrap(font, Component.literal(selected.title), x + 208, 76, 108, 0xFFD966);
        g.drawWordWrap(font, Component.literal(selected.info), x + 154, 112, 158, 0xFFFFFF);
        g.drawWordWrap(font, Component.literal("Навык: " + selected.ability), x + 154, 150, 158, 0x9FD3FF);
    }

    @Override public boolean isPauseScreen() { return false; }
}
