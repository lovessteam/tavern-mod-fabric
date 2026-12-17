package ru.tavernmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class TavernScreen extends Screen {
    private int selectedTab;

    public TavernScreen() {
        super(Component.literal("Таверна"));
    }

    @Override
    protected void init() {
        int panelLeft = (this.width - 256) / 2;
        int panelTop = (this.height - 190) / 2;
        int tabY = panelTop + 28;

        addRenderableWidget(Button.builder(Component.literal("Напитки"), button -> selectedTab = 0)
            .bounds(panelLeft + 12, tabY, 72, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Еда"), button -> selectedTab = 1)
            .bounds(panelLeft + 92, tabY, 64, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Гости"), button -> selectedTab = 2)
            .bounds(panelLeft + 164, tabY, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> onClose())
            .bounds(panelLeft + 176, panelTop + 162, 68, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - 256) / 2;
        int top = (this.height - 190) / 2;

        graphics.fill(left, top, left + 256, top + 190, 0xFF24180F);
        graphics.fill(left + 2, top + 2, left + 254, top + 188, 0xFFC09A68);
        graphics.fill(left + 5, top + 5, left + 251, top + 185, 0xFF5A3D28);
        graphics.fill(left + 8, top + 8, left + 248, top + 182, 0xFFB58B5B);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, top + 12, 0xFFFFE6B8);

        int slotStartX = left + 18;
        int slotStartY = top + 62;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int x = slotStartX + column * 24;
                int y = slotStartY + row * 24;
                graphics.fill(x, y, x + 20, y + 20, 0xFF392719);
                graphics.fill(x + 1, y + 1, x + 19, y + 19, 0xFF8B6947);
                graphics.fill(x + 3, y + 3, x + 17, y + 17, 0xFFB18A5D);
            }
        }

        String description = switch (selectedTab) {
            case 1 -> "Кухня: рецепты еды появятся здесь.";
            case 2 -> "Посетители: гости отдыхают за столами.";
            default -> "Бар: напитки и рецепты появятся здесь.";
        };
        graphics.drawCenteredString(this.font, description, this.width / 2, top + 145, 0xFF2D1B10);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
