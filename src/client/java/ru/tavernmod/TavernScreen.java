package ru.tavernmod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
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
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        extractBackground(graphics, mouseX, mouseY, partialTick);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
