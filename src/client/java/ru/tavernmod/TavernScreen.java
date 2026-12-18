package ru.tavernmod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Compact client-side control panel. Actions are sent as normal server commands,
 * so the server remains authoritative for balances, reputation and statistics.
 */
public final class TavernScreen extends Screen {
    public TavernScreen() {
        super(Component.literal("Таверна"));
    }

    @Override
    protected void init() {
        int panelWidth = 256;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - 222) / 2;
        int center = left + panelWidth / 2;

        addRenderableWidget(Button.builder(Component.literal("Баланс"), button -> runTavernCommand("balance"))
            .bounds(center - 116, top + 38, 108, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Репутация"), button -> runTavernCommand("reputation"))
            .bounds(center + 8, top + 38, 108, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Статистика"), button -> runTavernCommand("stats"))
            .bounds(center - 116, top + 66, 108, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Меню заказов"), button -> runTavernCommand("menu"))
            .bounds(center + 8, top + 66, 108, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Позвать посетителя"), button -> runTavernCommand("visitors spawn 1"))
            .bounds(center - 116, top + 94, 108, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Убрать посетителей"), button -> runTavernCommand("visitors clear"))
            .bounds(center + 8, top + 94, 108, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> onClose())
            .bounds(center - 40, top + 178, 80, 20).build());
    }

    private void runTavernCommand(String command) {
        if (minecraft != null && minecraft.player != null && minecraft.getConnection() != null) {
            minecraft.getConnection().sendCommand("tavern " + command);
        }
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
