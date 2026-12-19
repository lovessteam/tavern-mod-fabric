package ru.tavernmod;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;

import java.util.UUID;

public final class TavernMenuNetworking {
    private TavernMenuNetworking() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(TavernMenuRequest.TYPE, TavernMenuRequest.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(TavernMenuResponse.TYPE, TavernMenuResponse.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TavernMenuRequest.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (payload.action().startsWith("barrel:")) {
                String[] parts = payload.action().split(":");
                String message = "Неверная команда бочки";
                if (parts.length == 5) {
                    try {
                        BlockPos pos = new BlockPos(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
                        message = TavernBlocks.barrelMenuAction(player, pos, parts[4]);
                    } catch (RuntimeException ignored) { message = "Не удалось выполнить действие"; }
                }
                ServerPlayNetworking.send(player, new TavernMenuResponse("BARREL;" + message));
            } else {
                String message = handle(player, payload.action());
                sendState(player, message);
            }
        });
    }

    private static String handle(ServerPlayer player, String action) {
        UUID id = player.getUUID();
        String[] parts = action.split(":");
        if (parts.length == 0) return "Неизвестное действие";
        try {
            switch (parts[0]) {
                case "refresh" -> { return "Данные обновлены"; }
                case "buy" -> {
                    if (parts.length != 3) return "Неверные параметры покупки";
                    String name = parts[1];
                    int count = Integer.parseInt(parts[2]);
                    if (count < 1 || count > 64) return "Количество должно быть от 1 до 64";
                    Item item = TavernCommands.shopItem(name);
                    int price = TavernCommands.shopPrice(name);
                    if (item == null || price < 0) return "Такого товара нет в магазине";
                    int total = price * count;
                    if (!TavernEconomy.spend(id, total)) return "Недостаточно монет: нужно " + total;
                    if (!TavernCommands.addPurchasedItems(player, item, count)) {
                        TavernEconomy.give(id, total);
                        return "Нет места в инвентаре, покупка отменена";
                    }
                    TavernEconomy.recordExpense(id, total);
                    return "Куплено: " + count + " шт. за " + total + " монет";
                }
                case "price" -> {
                    if (parts.length != 3) return "Неверные параметры цены";
                    int delta = Integer.parseInt(parts[2]);
                    if (delta != -1 && delta != 1) return "Цена меняется на 1 монету";
                    if (!TavernEconomy.changePrice(id, parts[1], delta)) return "Цена должна быть от 1 до 64 монет";
                    return "Новая цена сохранена";
                }
                case "upgrade" -> {
                    if (parts.length != 2) return "Не выбрано улучшение";
                    String name = parts[1];
                    int level = TavernEconomy.upgradeLevel(id, name);
                    int cost = TavernEconomy.upgradeCost(name, level);
                    if (cost < 0) return "Улучшение уже максимального уровня или не существует";
                    if (!TavernEconomy.purchaseUpgrade(id, name)) return "Не хватает монет: нужно " + cost;
                    return "Улучшение приобретено: " + name + " " + (level + 1) + "/3";
                }
                case "cancel_order" -> {
                    if (parts.length != 2) return "Не указан номер заказа";
                    int orderIndex = Integer.parseInt(parts[1]);
                    return TavernVisitors.cancelPendingOrder(player, orderIndex)
                        ? "Заказ отменён" : "Этот заказ уже недоступен";
                }
                case "visitor_spawn" -> {
                    int spawned = TavernVisitors.spawnFor(player, 1);
                    return spawned > 0 ? "Новый посетитель приглашён" : "Нет свободных мест или рядом нет подходящей площадки";
                }
                case "visitor_clear" -> {
                    int removed = TavernVisitors.clearFor(player);
                    return "Убрано посетителей: " + removed;
                }
                default -> { return "Неизвестное действие"; }
            }
        } catch (RuntimeException exception) {
            return "Не удалось выполнить действие";
        }
    }

    public static void openMenu(ServerPlayer player) {
        sendState(player, "Меню таверны", true);
    }

    private static void sendState(ServerPlayer player, String message) {
        sendState(player, message, false);
    }

    private static void sendState(ServerPlayer player, String message, boolean open) {
        UUID id = player.getUUID();
        int reputation = TavernEconomy.reputation(id);
        int active = TavernVisitors.activeCount(id);
        int seated = TavernVisitors.seatedCount(id);
        int waiting = Math.max(0, active - seated);
        String data = TavernEconomy.balance(id) + ";"
            + reputation + ";"
            + TavernEconomy.completedOrders(id) + ";"
            + TavernEconomy.totalEarnings(id) + ";"
            + TavernEconomy.totalExpenses(id) + ";"
            + TavernEconomy.netProfit(id) + ";"
            + TavernEconomy.foodOrders(id) + ";"
            + TavernEconomy.drinkOrders(id) + ";"
            + active + ";"
            + seated + ";"
            + waiting + ";"
            + TavernEconomy.upgradeLevel(id, "tables") + ";"
            + TavernEconomy.upgradeLevel(id, "advertising") + ";"
            + TavernEconomy.upgradeLevel(id, "kitchen") + ";"
            + TavernEconomy.drinkPrice(id) + ";"
            + TavernEconomy.foodPrice(id) + ";"
            + message.replace(';', ',') + ";"
            + TavernVisitors.pendingOrders(id) + ";"
            + TavernEconomy.upgradeLevel(id, "cellar");
        ServerPlayNetworking.send(player, new TavernMenuResponse((open ? "OPEN;" : "") + data));
    }
}
