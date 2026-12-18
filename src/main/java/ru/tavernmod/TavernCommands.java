package ru.tavernmod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

public final class TavernCommands {
    private TavernCommands() {}


    private static Item shopItem(String name) {
        return switch (name) {
            case "beef" -> Items.COOKED_BEEF;
            case "carrot" -> Items.CARROT;
            case "potato" -> Items.POTATO;
            case "bowl" -> Items.BOWL;
            case "wheat" -> Items.WHEAT;
            case "egg" -> Items.EGG;
            case "berries" -> Items.SWEET_BERRIES;
            case "sugar" -> Items.SUGAR;
            case "bread" -> Items.BREAD;
            case "honeycomb" -> Items.HONEYCOMB;
            case "bottle" -> Items.GLASS_BOTTLE;
            case "grapes" -> ModItems.GRAPES;
            default -> null;
        };
    }

    private static int shopPrice(String name) {
        return switch (name) {
            case "beef" -> 4;
            case "carrot", "potato", "wheat", "berries", "sugar", "bread", "bottle" -> 2;
            case "bowl" -> 1;
            case "egg" -> 3;
            case "honeycomb" -> 5;
            case "grapes" -> 3;
            default -> -1;
        };
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("tavern")
                .then(Commands.literal("menu")
                    .executes(context -> {
                        context.getSource().sendSuccess(() -> Component.literal(
                            "Меню таверны: напитки — 3 монеты за заказ; тавернное рагу — 5 монет. "
                                + "Посетители могут заказать эль, сидр, медовуху, стаут, лагер, портер, "
                                + "красное и ягодное вино, ром, виски, водку, вишнёвый ликёр и Егермейстер; еда — рагу, мясной пирог, ягодный тарт и медовый хлеб (5 монет). Используй /tavern stats для статистики заказов и дохода."
                        ), false);
                        return 1;
                    }))
                .then(Commands.literal("balance")
                    .executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        int balance = TavernEconomy.balance(player.getUUID());
                        context.getSource().sendSuccess(
                            () -> Component.literal("Твой баланс: " + balance + " таверн. монет."), false);
                        return 1;
                    }))
                .then(Commands.literal("stats")
                    .executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        int orders = TavernEconomy.completedOrders(player.getUUID());
                        int earnings = TavernEconomy.totalEarnings(player.getUUID());
                        context.getSource().sendSuccess(() -> Component.literal(
                            "Статистика таверны: выполнено заказов — " + orders
                                + ", заработано монет — " + earnings + "."), false);
                        return 1;
                    }))
                .then(Commands.literal("reputation")
                    .executes(context -> {
                        ServerPlayer player = context.getSource().getPlayerOrException();
                        int reputation = TavernEconomy.reputation(player.getUUID());
                        String level = TavernEconomy.reputationLevel(reputation);
                        context.getSource().sendSuccess(
                            () -> Component.literal("Репутация таверны: " + reputation
                                + "/100. Уровень: " + level + "."), false);
                        return 1;
                    }))
                .then(Commands.literal("shop")
                    .then(Commands.literal("list")
                        .executes(context -> {
                            context.getSource().sendSuccess(() -> Component.literal(
                                "Магазин ингредиентов (цена за 1 шт.): beef 4, carrot 2, potato 2, bowl 1, "
                                    + "wheat 2, egg 3, berries 2, sugar 2, bread 2, honeycomb 5, bottle 2, grapes 3. "
                                    + "Покупка: /tavern shop buy <ингредиент> <количество>."
                            ), false);
                            return 1;
                        }))
                    .then(Commands.literal("buy")
                        .then(Commands.argument("ингредиент", StringArgumentType.word())
                            .then(Commands.argument("количество", IntegerArgumentType.integer(1, 64))
                                .executes(context -> {
                                    ServerPlayer player = context.getSource().getPlayerOrException();
                                    String ingredient = StringArgumentType.getString(context, "ингредиент");
                                    int count = IntegerArgumentType.getInteger(context, "количество");
                                    Item item = shopItem(ingredient);
                                    int price = shopPrice(ingredient);
                                    if (item == null || price < 0) {
                                        context.getSource().sendFailure(Component.literal(
                                            "Неизвестный ингредиент. Посмотри список: /tavern shop list."));
                                        return 0;
                                    }
                                    int total = price * count;
                                    if (!TavernEconomy.spend(player.getUUID(), total)) {
                                        context.getSource().sendFailure(Component.literal(
                                            "Недостаточно монет. Нужно: " + total + "."));
                                        return 0;
                                    }
                                    ItemStack stack = new ItemStack(item, count);
                                    if (!player.getInventory().add(stack)) {
                                        TavernEconomy.give(player.getUUID(), total);
                                        context.getSource().sendFailure(Component.literal(
                                            "В инвентаре недостаточно места; покупка отменена."));
                                        return 0;
                                    }
                                    context.getSource().sendSuccess(() -> Component.literal(
                                        "Куплено: " + count + " × " + item.getName(new ItemStack(item)).getString()
                                            + " за " + total + " монет."), false);
                                    return 1;
                                })))))
                .then(Commands.literal("upgrades")
                    .then(Commands.literal("list")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            UUID id = player.getUUID();
                            int tables = TavernEconomy.upgradeLevel(id, "tables");
                            int advertising = TavernEconomy.upgradeLevel(id, "advertising");
                            int kitchen = TavernEconomy.upgradeLevel(id, "kitchen");
                            context.getSource().sendSuccess(() -> Component.literal(
                                "Улучшения таверны: Столики " + tables + "/3 (+" + (tables * 2)
                                    + " мест); Реклама " + advertising + "/3 (быстрее гости); Кухня "
                                    + kitchen + "/3 (+" + kitchen + " монет за заказ еды). "
                                    + "Покупка: /tavern upgrades buy <tables|advertising|kitchen>."
                            ), false);
                            return 1;
                        }))
                    .then(Commands.literal("buy")
                        .then(Commands.argument("улучшение", StringArgumentType.word())
                            .executes(context -> {
                                ServerPlayer player = context.getSource().getPlayerOrException();
                                String upgrade = StringArgumentType.getString(context, "улучшение");
                                int level = TavernEconomy.upgradeLevel(player.getUUID(), upgrade);
                                int cost = TavernEconomy.upgradeCost(upgrade, level);
                                if (cost < 0) {
                                    context.getSource().sendFailure(Component.literal(
                                        "Неизвестное или уже максимальное улучшение. Доступны: tables, advertising, kitchen."));
                                    return 0;
                                }
                                if (!TavernEconomy.purchaseUpgrade(player.getUUID(), upgrade)) {
                                    context.getSource().sendFailure(Component.literal(
                                        "Не хватает монет для улучшения. Стоимость: " + cost + "."));
                                    return 0;
                                }
                                context.getSource().sendSuccess(() -> Component.literal(
                                    "Улучшение " + upgrade + " куплено! Уровень: " + (level + 1) + "/3. "
                                        + "Остаток: " + TavernEconomy.balance(player.getUUID()) + " монет."), false);
                                return 1;
                            })))))
                .then(Commands.literal("pay")
                    .then(Commands.argument("игрок", EntityArgument.player())
                        .then(Commands.argument("сумма", IntegerArgumentType.integer(1))
                            .executes(context -> {
                                ServerPlayer sender = context.getSource().getPlayerOrException();
                                ServerPlayer target = EntityArgument.getPlayer(context, "игрок");
                                int amount = IntegerArgumentType.getInteger(context, "сумма");
                                if (!TavernEconomy.transfer(sender.getUUID(), target.getUUID(), amount)) {
                                    context.getSource().sendFailure(Component.literal(
                                        "Недостаточно монет или перевод невозможен."));
                                    return 0;
                                }
                                context.getSource().sendSuccess(
                                    () -> Component.literal("Переведено " + amount + " монет игроку "
                                        + target.getName().getString() + "."), false);
                                target.sendSystemMessage(Component.literal(
                                    "Ты получил " + amount + " таверн. монет от "
                                        + sender.getName().getString() + "."));
                                return 1;
                            }))))
                .then(Commands.literal("give")
                    .requires(Commands.hasPermission(Commands.LEVEL_ADMINS))
                    .then(Commands.argument("игрок", EntityArgument.player())
                        .then(Commands.argument("сумма", IntegerArgumentType.integer(1))
                            .executes(context -> {
                                ServerPlayer target = EntityArgument.getPlayer(context, "игрок");
                                int amount = IntegerArgumentType.getInteger(context, "сумма");
                                if (!TavernEconomy.give(target.getUUID(), amount)) {
                                    context.getSource().sendFailure(Component.literal("Не удалось выдать монеты."));
                                    return 0;
                                }
                                context.getSource().sendSuccess(
                                    () -> Component.literal("Выдано " + amount + " монет игроку "
                                        + target.getName().getString() + "."), true);
                                target.sendSystemMessage(Component.literal(
                                    "Администратор выдал тебе " + amount + " таверн. монет."));
                                return 1;
                            }))))
            )
        );
    }
}
