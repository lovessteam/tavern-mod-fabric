package ru.tavernmod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class TavernScreen extends Screen {
    private static TavernScreen current;
    private static String lastMessage = "Подключение к таверне...";
    private static int balance, reputation, orders, earnings, expenses, netProfit, foodOrders, drinkOrders, visitors, seated, waiting;
    private static int tables, advertising, kitchen, cellar, drinkPrice = 3, foodPrice = 5;
    private static String[] pendingOrders = new String[0];
    private int purchaseQuantity = 1;
    private int page;
    private int refreshTicker;
    private Button statusButton;
    private Button infoButton;

    public TavernScreen() {
        super(Component.literal("Таверна"));
        current = this;
    }

    public static void receive(String data) {
        String[] p = data.split(";", -1);
        if (p.length >= 19) {
            try {
                balance = Integer.parseInt(p[0]);
                reputation = Integer.parseInt(p[1]);
                orders = Integer.parseInt(p[2]);
                earnings = Integer.parseInt(p[3]);
                expenses = Integer.parseInt(p[4]);
                netProfit = Integer.parseInt(p[5]);
                foodOrders = Integer.parseInt(p[6]);
                drinkOrders = Integer.parseInt(p[7]);
                visitors = Integer.parseInt(p[8]);
                seated = Integer.parseInt(p[9]);
                waiting = Integer.parseInt(p[10]);
                tables = Integer.parseInt(p[11]);
                advertising = Integer.parseInt(p[12]);
                kitchen = Integer.parseInt(p[13]);
                drinkPrice = Integer.parseInt(p[14]);
                foodPrice = Integer.parseInt(p[15]);
                lastMessage = p[16];
                pendingOrders = p[17].isEmpty() ? new String[0] : p[17].split("\\|");
                cellar = Integer.parseInt(p[18]);
            } catch (NumberFormatException ignored) {
                lastMessage = "Ошибка данных меню";
            }
        }
        if (current != null) current.refreshPage();
    }

    private static void request(String action) {
        if (net.minecraft.client.Minecraft.getInstance().getConnection() != null) {
            ClientPlayNetworking.send(new TavernMenuRequest(action));
        }
    }

    private void action(String action) {
        request(action);
    }

    @Override
    protected void init() {
        current = this;
        int panelWidth = 360;
        int left = (width - panelWidth) / 2;
        int top = Math.max(8, (height - 330) / 2);
        int gap = 6;
        int tabWidth = (panelWidth - 24 - gap * 4) / 5;

        addRenderableWidget(Button.builder(Component.literal("Обзор"), b -> setPage(0))
            .bounds(left + 12, top + 28, tabWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Меню"), b -> setPage(1))
            .bounds(left + 12 + tabWidth + gap, top + 28, tabWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Магазин"), b -> setPage(2))
            .bounds(left + 12 + (tabWidth + gap) * 2, top + 28, tabWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Улучш."), b -> setPage(3))
            .bounds(left + 12 + (tabWidth + gap) * 3, top + 28, tabWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Заказы"), b -> setPage(4))
            .bounds(left + 12 + (tabWidth + gap) * 4, top + 28, tabWidth, 20).build());

        statusButton = Button.builder(Component.literal(lastMessage), b -> request("refresh"))
            .bounds(left + 12, top + 274, panelWidth - 24, 20).build();
        statusButton.active = false;
        addRenderableWidget(statusButton);
        infoButton = Button.builder(Component.literal(""), b -> {})
            .bounds(left + 12, top + 4, panelWidth - 24, 20).build();
        infoButton.active = false;
        addRenderableWidget(infoButton);

        buildPage(left, top);
        addRenderableWidget(Button.builder(Component.literal("Обновить"), b -> request("refresh"))
            .bounds(left + 12, top + 302, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
            .bounds(left + panelWidth - 112, top + 302, 100, 20).build());
        updateLabels();
    }

    private void setPage(int next) {
        page = next;
        clearWidgets();
        init();
    }

    private void addLocalButton(int x, int y, int w, String label, Runnable callback) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> callback.run())
            .bounds(x, y, w, 22).build());
    }

    private void addActionButton(int x, int y, int w, String label, String action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action(action))
            .bounds(x, y, w, 22).build());
    }

    private void addCompactInfo(int x, int y, int w, String label) {
        Button b = Button.builder(Component.literal(label), button -> {})
            .bounds(x, y, w, 12).build();
        b.active = false;
        addRenderableWidget(b);
    }

    private void addInfo(int x, int y, int w, String label) {
        Button b = Button.builder(Component.literal(label), button -> {})
            .bounds(x, y, w, 22).build();
        b.active = false;
        addRenderableWidget(b);
    }

    private void buildPage(int left, int top) {
        int x = left + 12;
        int y = top + 60;
        int w = 165;
        int right = x + w + 6;
        if (page == 0) {
            addInfo(x, y, w, "Монеты: " + balance);
            addInfo(right, y, w, "Репутация: " + reputation + "/100");
            addInfo(x, y + 25, w, "Выполнено заказов: " + orders);
            addInfo(right, y + 25, w, "Выручка: " + earnings);
            addInfo(x, y + 50, w, "Расходы: " + expenses);
            addInfo(right, y + 50, w, "Чистая прибыль: " + netProfit);
            addInfo(x, y + 75, w, "Заказы еды: " + foodOrders);
            addInfo(right, y + 75, w, "Заказы напитков: " + drinkOrders);
            addInfo(x, y + 100, w, "Посетителей: " + visitors);
            addInfo(right, y + 100, w, "За столиками: " + seated);
            addInfo(x, y + 125, w, "Ожидают места: " + waiting);
            addActionButton(right, y + 125, w, "Позвать посетителя", "visitor_spawn");
            addActionButton(x, y + 155, panelWidthSafe(), "Убрать своих посетителей", "visitor_clear");
        } else if (page == 1) {
            String[] drinks = {"Эль", "Сидр", "Медовуха", "Стаут", "Лагер", "Портер",
                "Красное вино", "Ягодное вино", "Ром", "Виски", "Водка",
                "Вишнёвый ликёр", "Егермейстер", "Red Bull"};
            String[] food = {"Тавернное рагу", "Мясной пирог", "Ягодный тарт", "Медовый хлеб"};
            addInfo(x, y - 22, w, "НАПИТКИ");
            addInfo(right, y - 22, w, "БЛЮДА");
            for (int i = 0; i < drinks.length; i++) {
                addCompactInfo(x, y + i * 12, w, drinks[i]);
            }
            for (int i = 0; i < food.length; i++) {
                addCompactInfo(right, y + i * 18, w, food[i]);
            }
            addInfo(x, y + 160, w, "14 напитков — цена: " + drinkPrice);
            addLocalButton(x, y + 184, 48, "−", () -> action("price:drink:-1"));
            addLocalButton(x + 54, y + 184, 48, "+", () -> action("price:drink:1"));
            addInfo(right, y + 160, w, "4 блюда — цена: " + foodPrice);
            addLocalButton(right, y + 184, 48, "−", () -> action("price:food:-1"));
            addLocalButton(right + 54, y + 184, 48, "+", () -> action("price:food:1"));
        } else if (page == 2) {
            String[][] goods = {
                {"beef","Говядина — 4","4"}, {"carrot","Морковь — 2","2"},
                {"potato","Картофель — 2","2"}, {"bowl","Миска — 1","1"},
                {"wheat","Пшеница — 2","2"}, {"egg","Яйцо — 3","3"},
                {"berries","Ягоды — 2","2"}, {"sugar","Сахар — 2","2"},
                {"bread","Хлеб — 2","2"}, {"honeycomb","Соты — 5","5"},
                {"bottle","Бутылка — 2","2"}, {"grapes","Виноград — 3","3"}
            };
            for (int i = 0; i < goods.length; i++) {
                int col = i % 2, row = i / 2;
                int unitPrice = Integer.parseInt(goods[i][2]);
                addActionButton(x + col * (w + 6), y + row * 25, w,
                    goods[i][1] + " ×" + purchaseQuantity + " — " + (unitPrice * purchaseQuantity),
                    "buy:" + goods[i][0] + ":" + purchaseQuantity);
            }
            addLocalButton(x, y + 156, 48, "−", () -> { purchaseQuantity = Math.max(1, purchaseQuantity - 1); refreshPage(); });
            addInfo(x + 54, y + 156, 220, "Количество: " + purchaseQuantity + " шт.");
            addLocalButton(x + 282, y + 156, 48, "+", () -> { purchaseQuantity = Math.min(64, purchaseQuantity + 1); refreshPage(); });
            addInfo(x, y + 184, panelWidthSafe(), "Цена указана за всю выбранную партию (монеты).");
        } else if (page == 4) {
            addInfo(x, y - 22, panelWidthSafe(), "АКТИВНЫЕ ЗАКАЗЫ: " + pendingOrders.length);
            if (pendingOrders.length == 0) {
                addInfo(x, y + 8, panelWidthSafe(), "Нет заказов, ожидающих подачи.");
                addInfo(x, y + 36, panelWidthSafe(), "Новые заказы появятся после посадки гостей.");
            } else {
                for (int i = 0; i < pendingOrders.length; i++) {
                    addInfo(x, y + i * 25, 270, pendingOrders[i]);
                    addActionButton(x + 276, y + i * 25, 60, "Отмена", "cancel_order:" + i);
                }
            }
        } else {
            addInfo(x, y, w, "Столы: " + tables + "/3");
            addActionButton(right, y, w, (TavernEconomy.upgradeCost("tables", tables) < 0 ? "MAX" : "Купить — " + TavernEconomy.upgradeCost("tables", tables)), "upgrade:tables");
            addInfo(x, y + 32, w, "Реклама: " + advertising + "/3");
            addActionButton(right, y + 32, w, (TavernEconomy.upgradeCost("advertising", advertising) < 0 ? "MAX" : "Купить — " + TavernEconomy.upgradeCost("advertising", advertising)), "upgrade:advertising");
            addInfo(x, y + 64, w, "Кухня: " + kitchen + "/3");
            addActionButton(right, y + 64, w, (TavernEconomy.upgradeCost("kitchen", kitchen) < 0 ? "MAX" : "Купить — " + TavernEconomy.upgradeCost("kitchen", kitchen)), "upgrade:kitchen");
            addInfo(x, y + 96, w, "Погреб: " + cellar + "/3");
            addActionButton(right, y + 96, w, (TavernEconomy.upgradeCost("cellar", cellar) < 0 ? "MAX" : "Купить — " + TavernEconomy.upgradeCost("cellar", cellar)), "upgrade:cellar");
            addInfo(x, y + 132, panelWidthSafe(), "Столы: +2 места/уровень. Реклама: больше гостей.");
            addInfo(x, y + 156, panelWidthSafe(), "Кухня: +1 монета за еду. Погреб: брожение быстрее на 10%/уровень.");
        }
    }

    private int panelWidthSafe() { return 336; }

    private void refreshPage() {
        clearWidgets();
        init();
    }

    private void updateLabels() {
        if (statusButton != null) statusButton.setMessage(Component.literal(lastMessage));
        if (infoButton != null) infoButton.setMessage(Component.literal(
            "Баланс: " + balance + " монет   |   Репутация: " + reputation + "/100"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        extractBackground(graphics, mouseX, mouseY, partialTick);
        int panelWidth = 360;
        int left = (width - panelWidth) / 2;
        int top = Math.max(8, (height - 330) / 2);
        graphics.fill(left - 2, top - 2, left + panelWidth + 2, top + 334, 0xE6000000);
        graphics.fill(left, top, left + panelWidth, top + 330, 0xE61B2925);
        graphics.fill(left, top, left + panelWidth, top + 2, 0xFFB88A4A);
        graphics.fill(left, top + 25, left + panelWidth, top + 26, 0xFF52685C);
        if (page == 1) {
            int contentTop = top + 48;
            graphics.fill(left + 8, contentTop, left + 178, top + 270, 0xB92D2118);
            graphics.fill(left + 182, contentTop, left + 352, top + 270, 0xB92D2118);
            graphics.fill(left + 8, contentTop, left + 178, contentTop + 2, 0xFFD09A55);
            graphics.fill(left + 182, contentTop, left + 352, contentTop + 2, 0xFFD09A55);
            graphics.fill(left + 178, contentTop + 8, left + 182, top + 262, 0xFF6D5035);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, page == 1 ? "М Е Н Ю   Т А В Е Р Н Ы" : "Т А В Е Р Н А Я",
            width / 2, top - 17, 0xFFFFD58A);
    }

    @Override
    public void tick() {
        super.tick();
        if (page == 4 && ++refreshTicker >= 20) {
            refreshTicker = 0;
            request("refresh");
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        if (current == this) current = null;
        super.removed();
    }
}
