package ru.rnc.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.rnc.Job;
import ru.rnc.Net;
import ru.rnc.Race;

public class ChooseScreen extends Screen {
    private int race = 0, job = 0;

    public ChooseScreen() { super(Component.literal("Выбери расу и класс")); }

    @Override
    protected void init() {
        for (Race r : Race.values()) {
            String mark = r.ordinal() == race ? "> " : "";
            addRenderableWidget(Button.builder(Component.literal(mark + r.title), b -> { race = r.ordinal(); rebuildWidgets(); })
                    .bounds(width / 2 - 155, 35 + r.ordinal() * 22, 150, 20).build());
        }
        for (Job j : Job.values()) {
            String mark = j.ordinal() == job ? "> " : "";
            addRenderableWidget(Button.builder(Component.literal(mark + j.title), b -> { job = j.ordinal(); rebuildWidgets(); })
                    .bounds(width / 2 + 5, 35 + j.ordinal() * 22, 150, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Начать игру"), b -> {
            ClientPlayNetworking.send(new Net.Choose(race, job));
            minecraft.setScreen(null);
        }).bounds(width / 2 - 75, height - 30, 150, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 15, 0xFFFFFF);
        g.drawCenteredString(font, Race.values()[race].info, width / 2, 150, 0xFFD966);
        g.drawCenteredString(font, Job.values()[job].info, width / 2, 164, 0x9FD3FF);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }
}
