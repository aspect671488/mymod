package ru.rnc.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.rnc.Net;
import ru.rnc.Node;
import ru.rnc.Role;

public class SkillScreen extends Screen {
    private final Role role;
    private final int mask;

    public SkillScreen(int role, int mask) {
        super(Component.literal("Древо навыков"));
        this.role = Role.values()[role];
        this.mask = mask;
    }

    private int x(Node n) { return width / 2 + (n.ordinal() < 2 ? -150 : 20); }
    private int y(Node n) { return n.parent < 0 ? 70 : 130; }

    @Override
    protected void init() {
        for (Node n : Node.values()) {
            String state = n.in(mask) ? " [изучено]" : " (" + n.cost + " ур.)";
            Button b = Button.builder(Component.literal(n.title + state),
                            btn -> ClientPlayNetworking.send(new Net.Act(1, n.ordinal())))
                    .bounds(x(n), y(n), 130, 20)
                    .tooltip(Tooltip.create(Component.literal(n == Node.ABILITY ? role.ability + " (клавиша R)" : n.info)))
                    .build();
            b.active = !n.in(mask) && (n.parent < 0 || Node.values()[n.parent].in(mask))
                    && minecraft.player.experienceLevel >= n.cost;
            addRenderableWidget(b);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        g.fill(width / 2 - 166, 14, width / 2 + 166, 170, 0xE0151018);
        g.renderOutline(width / 2 - 166, 14, 332, 156, 0xFFC9A227);
        for (Node n : Node.values()) { // линии дерева
            if (n.parent >= 0) {
                int cx = x(n) + 65;
                g.fill(cx - 1, 90, cx + 1, 130, n.in(mask) ? 0xFFFFD966 : 0xFF555555);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 24, 0xFFD966);
        g.drawCenteredString(font, role.title + "  |  Уровень опыта: " + minecraft.player.experienceLevel,
                width / 2, 44, 0xFFFFFF);
    }

    @Override public boolean isPauseScreen() { return false; }
}
