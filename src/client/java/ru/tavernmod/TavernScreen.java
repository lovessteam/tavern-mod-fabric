package ru.tavernmod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Tavern dashboard. Commands are handled by the server, which remains
 * authoritative for all player balances, reputation and visitor state.
 */
public final class TavernScreen extends Screen {
    public TavernScreen() {
        super(Component.literal("Управление таверной"));
    }

    @Override
    protected void init() {
        int panelWidth = 292;
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - 260) / 2;
        int columnGap = 8;
        int buttonWidth = (panelWidth - 24) / 2;
        int right = left + 12 + buttonWidth + columnGap;

        addRenderableWidget(Button.builder(Component.literal("Баланс"), button -> runTavernCommand("balance"))
            .bounds(left + 12, top + 34, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Репутация"), button -> runTavernCommand("reputation"))
            .bounds(right, top + 34, buttonWidth, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Статистика дохода"), button -> runTavernCommand("stats"))
            .bounds(left + 12, top + 62, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Меню и цены"), button -> runTavernCommand("menu"))
            .bounds(right, top + 62, buttonWidth, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Магазин ингредиентов"), button -> runTavernCommand("shop list"))
            .bounds(left + 12, top + 90, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Улучшения"), button -> runTavernCommand("upgrades list"))
            .bounds(right, top + 90, buttonWidth, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Статус посетителей"), button -> runTavernCommand("visitors status"))
            .bounds(left + 12, top + 126, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Позвать посетителя"), button -> runTavernCommand("visitors spawn 1"))
            .bounds(right, top + 126, buttonWidth, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Убрать своих посетителей"), button -> runTavernCommand("visitors clear"))
            .bounds(left + 12, top + 154, panelWidth - 24, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), button -> onClose())
            .bounds(this.width / 2 - 48, top + 218, 96, 20).build());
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
