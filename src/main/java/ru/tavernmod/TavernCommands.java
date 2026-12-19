package ru.tavernmod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

public final class TavernCommands {
    private TavernCommands() {}

    static Item shopItem(String name) {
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

    static boolean addPurchasedItems(ServerPlayer player, Item item, int count) {
        var inventory = player.getInventory();
        ItemStack[] before = new ItemStack[inventory.getContainerSize()];
        for (int i = 0; i < before.length; i++) before[i] = inventory.getItem(i).copy();

        ItemStack purchased = new ItemStack(item, count);
        inventory.add(purchased);
        if (purchased.isEmpty()) return true;

        for (int i = 0; i < before.length; i++) inventory.setItem(i, before[i]);
        return false;
    }

    static Item menuItem(String name) {
        return switch (name) {
            case "tavern_stew" -> ModItems.TAVERN_STEW;
            case "meat_pie" -> ModItems.MEAT_PIE;
            case "berry_tart" -> ModItems.BERRY_TART;
            case "honey_bread" -> ModItems.HONEY_BREAD;
            case "ale" -> ModItems.ALE;
            case "cider" -> ModItems.CIDER;
            case "mead" -> ModItems.MEAD;
            case "stout" -> ModItems.STOUT;
            case "lager" -> ModItems.LAGER;
            case "porter" -> ModItems.PORTER;
            case "red_wine" -> ModItems.RED_WINE;
            case "berry_wine" -> ModItems.BERRY_WINE;
            case "rum" -> ModItems.RUM;
            case "whiskey" -> ModItems.WHISKEY;
            case "vodka" -> ModItems.VODKA;
            case "cherry_liqueur" -> ModItems.CHERRY_LIQUEUR;
            case "jagermeister" -> ModItems.JAGERMEISTER;
            case "red_bull" -> ModItems.RED_BULL;
            default -> null;
        };
    }

    static int shopPrice(String name) {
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

    private static boolean isStockFood(Item item) {
        return item == ModItems.TAVERN_STEW || item == ModItems.MEAT_PIE
            || item == ModItems.BERRY_TART || item == ModItems.HONEY_BREAD;
    }

    private static boolean isStockDrink(Item item) {
        return item == ModItems.ALE || item == ModItems.CIDER || item == ModItems.MEAD
            || item == ModItems.STOUT || item == ModItems.LAGER || item == ModItems.PORTER
            || item == ModItems.RED_WINE || item == ModItems.BERRY_WINE || item == ModItems.RUM
            || item == ModItems.WHISKEY || item == ModItems.VODKA
            || item == ModItems.CHERRY_LIQUEUR || item == ModItems.JAGERMEISTER
            || item == ModItems.RED_BULL;
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var root = Commands.literal("tavern");

            root.then(Commands.literal("menu").executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                int drinkPrice = TavernEconomy.drinkPrice(player.getUUID());
                int foodPrice = TavernEconomy.foodPrice(player.getUUID());
                context.getSource().sendSuccess(() -> Component.literal(
                    "Меню таверны: напитки — " + drinkPrice
                        + " монет; еда — " + foodPrice
                        + " монет. Цены меняются в отдельном меню клавишей O. Используй /tavern stats для статистики."
                ), false);
                return 1;
            }));

            root.then(Commands.literal("stock").executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                ServerLevel level = (ServerLevel) player.level();
                BlockPos center = player.blockPosition();
                int food = 0;
                int drinks = 0;
                int containers = 0;
                for (BlockPos pos : BlockPos.betweenClosed(
                        center.offset(-16, -8, -16), center.offset(16, 8, 16))) {
                    if (!(level.getBlockEntity(pos) instanceof Container container)) continue;
                    containers++;
                    for (int slot = 0; slot < container.getContainerSize(); slot++) {
                        ItemStack stack = container.getItem(slot);
                        if (isStockFood(stack.getItem())) food += stack.getCount();
                        else if (isStockDrink(stack.getItem())) drinks += stack.getCount();
                    }
                }
                int rackDrinks = TavernBlocks.countStoredRackDrinks(level, center, 16);
                final int foodStock = food;
                final int chestDrinkStock = drinks;
                final int containerCount = containers;
                context.getSource().sendSuccess(() -> Component.literal(
                    "Запасы в радиусе 16 блоков: еда — " + foodStock
                        + ", напитки — " + (chestDrinkStock + rackDrinks)
                        + " (в сундуках: " + chestDrinkStock + ", на винных стойках: " + rackDrinks
                        + "). Проверено контейнеров: " + containerCount + "."
                ), false);
                return 1;
            }));

            root.then(Commands.literal("balance").executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                int balance = TavernEconomy.balance(player.getUUID());
                context.getSource().sendSuccess(
                    () -> Component.literal("Твой баланс: " + balance + " таверн. монет."), false);
                return 1;
            }));

            root.then(Commands.literal("stats").executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                int orders = TavernEconomy.completedOrders(player.getUUID());
                int earnings = TavernEconomy.totalEarnings(player.getUUID());
                context.getSource().sendSuccess(() -> Component.literal(
                    "Статистика таверны: выполнено заказов — " + orders
                        + " (еда: " + TavernEconomy.foodOrders(player.getUUID())
                        + ", напитки: " + TavernEconomy.drinkOrders(player.getUUID())
                        + "), заработано монет — " + earnings + "."), false);
                return 1;
            }));

            root.then(Commands.literal("reputation").executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                int reputation = TavernEconomy.reputation(player.getUUID());
                context.getSource().sendSuccess(() -> Component.literal(
                    "Репутация таверны: " + reputation + "/100. Уровень: "
                        + TavernEconomy.reputationLevel(reputation) + "."), false);
                return 1;
            }));

            var shop = Commands.literal("shop");
            shop.then(Commands.literal("list").executes(context -> {
                context.getSource().sendSuccess(() -> Component.literal(
                    "Ингредиенты (цена за штуку): beef 4, carrot 2, potato 2, bowl 1, wheat 2, "
                        + "egg 3, berries 2, sugar 2, bread 2, honeycomb 5, bottle 2, grapes 3. "
                        + "Покупка: /tavern shop buy <ингредиент> <количество>."
                ), false);
                return 1;
            }));

            var shopBuy = Commands.literal("buy");
            var ingredient = Commands.argument("ингредиент", StringArgumentType.word());
            ingredient.then(Commands.argument("количество", IntegerArgumentType.integer(1, 64))
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    String name = StringArgumentType.getString(context, "ингредиент");
                    int count = IntegerArgumentType.getInteger(context, "количество");
                    Item item = shopItem(name);
                    int unitPrice = shopPrice(name);
                    if (item == null || unitPrice < 0) {
                        context.getSource().sendFailure(Component.literal(
                            "Неизвестный ингредиент. Посмотри список: /tavern shop list."));
                        return 0;
                    }

                    int total = unitPrice * count;
                    if (!TavernEconomy.spend(player.getUUID(), total)) {
                        context.getSource().sendFailure(Component.literal("Недостаточно монет. Нужно: " + total + "."));
                        return 0;
                    }

                    if (!addPurchasedItems(player, item, count)) {
                        TavernEconomy.give(player.getUUID(), total);
                        context.getSource().sendFailure(Component.literal(
                            "В инвентаре недостаточно места; покупка отменена."));
                        return 0;
                    }

                    TavernEconomy.recordExpense(player.getUUID(), total);
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Куплено: " + count + " × " + item.getName(new ItemStack(item)).getString()
                            + " за " + total + " монет."), false);
                    return 1;
                }));
            shopBuy.then(ingredient);
            shop.then(shopBuy);
            root.then(shop);

            var upgrades = Commands.literal("upgrades");
            upgrades.then(Commands.literal("list").executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                UUID id = player.getUUID();
                int tables = TavernEconomy.upgradeLevel(id, "tables");
                int advertising = TavernEconomy.upgradeLevel(id, "advertising");
                int kitchen = TavernEconomy.upgradeLevel(id, "kitchen");
                context.getSource().sendSuccess(() -> Component.literal(
                    "Улучшения: tables " + tables + "/3 (+" + (tables * 2)
                        + " мест), advertising " + advertising + "/3 (гости приходят быстрее), kitchen "
                        + kitchen + "/3 (+" + kitchen + " монет за еду). "
                        + "Покупка: /tavern upgrades buy <tables|advertising|kitchen>."
                ), false);
                return 1;
            }));

            var upgradeBuy = Commands.literal("buy");
            upgradeBuy.then(Commands.argument("улучшение", StringArgumentType.word()).executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                String name = StringArgumentType.getString(context, "улучшение");
                int level = TavernEconomy.upgradeLevel(player.getUUID(), name);
                int cost = TavernEconomy.upgradeCost(name, level);
                if (cost < 0) {
                    context.getSource().sendFailure(Component.literal(
                        "Неизвестное или максимальное улучшение. Доступны: tables, advertising, kitchen."));
                    return 0;
                }
                if (!TavernEconomy.purchaseUpgrade(player.getUUID(), name)) {
                    context.getSource().sendFailure(Component.literal(
                        "Не хватает монет для улучшения. Стоимость: " + cost + "."));
                    return 0;
                }
                context.getSource().sendSuccess(() -> Component.literal(
                    "Улучшение " + name + " куплено! Уровень: " + (level + 1)
                        + "/3. Остаток: " + TavernEconomy.balance(player.getUUID()) + " монет."), false);
                return 1;
            }));
            upgrades.then(upgradeBuy);
            root.then(upgrades);

            var pay = Commands.literal("pay");
            pay.then(Commands.argument("игрок", EntityArgument.player())
                .then(Commands.argument("сумма", IntegerArgumentType.integer(1)).executes(context -> {
                    ServerPlayer sender = context.getSource().getPlayerOrException();
                    ServerPlayer target = EntityArgument.getPlayer(context, "игрок");
                    int amount = IntegerArgumentType.getInteger(context, "сумма");
                    if (!TavernEconomy.transfer(sender.getUUID(), target.getUUID(), amount)) {
                        context.getSource().sendFailure(Component.literal("Недостаточно монет или перевод невозможен."));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Переведено " + amount + " монет игроку " + target.getName().getString() + "."), false);
                    target.sendSystemMessage(Component.literal(
                        "Ты получил " + amount + " таверн. монет от " + sender.getName().getString() + "."));
                    return 1;
                })));
            root.then(pay);

            var give = Commands.literal("give").requires(Commands.hasPermission(Commands.LEVEL_ADMINS));
            give.then(Commands.argument("игрок", EntityArgument.player())
                .then(Commands.argument("сумма", IntegerArgumentType.integer(1)).executes(context -> {
                    ServerPlayer target = EntityArgument.getPlayer(context, "игрок");
                    int amount = IntegerArgumentType.getInteger(context, "сумма");
                    if (!TavernEconomy.give(target.getUUID(), amount)) {
                        context.getSource().sendFailure(Component.literal("Не удалось выдать монеты."));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal(
                        "Выдано " + amount + " монет игроку " + target.getName().getString() + "."), true);
                    target.sendSystemMessage(Component.literal(
                        "Администратор выдал тебе " + amount + " таверн. монет."));
                    return 1;
                })));
            root.then(give);

            dispatcher.register(root);
        });
    }
}
