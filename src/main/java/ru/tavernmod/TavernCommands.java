package ru.tavernmod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class TavernCommands {
    private TavernCommands() {}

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
