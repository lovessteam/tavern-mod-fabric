package ru.tavernmod;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Server-side wallet storage persisted in the active world's save directory.
 */
public final class TavernEconomy {
    public static final int STARTING_BALANCE = 25;
    private static final ConcurrentMap<UUID, Integer> BALANCES = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, Integer> REPUTATION = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, Integer> COMPLETED_ORDERS = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, Integer> TOTAL_EARNINGS = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, Integer> TOTAL_EXPENSES = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, Integer> FOOD_ORDERS = new ConcurrentHashMap<>();
    private static final ConcurrentMap<UUID, Integer> DRINK_ORDERS = new ConcurrentHashMap<>();
    private static final ConcurrentMap<String, Integer> UPGRADES = new ConcurrentHashMap<>();
    private static final ConcurrentMap<String, Integer> PRICES = new ConcurrentHashMap<>();
    private static Path saveFile;

    private TavernEconomy() {}

    public static synchronized void load(MinecraftServer server) {
        saveFile = server.getWorldPath(LevelResource.ROOT).resolve("tavern-economy.properties");
        BALANCES.clear();
        REPUTATION.clear();
        COMPLETED_ORDERS.clear();
        TOTAL_EARNINGS.clear();
        TOTAL_EXPENSES.clear();
        FOOD_ORDERS.clear();
        DRINK_ORDERS.clear();
        UPGRADES.clear();
        PRICES.clear();

        if (!Files.exists(saveFile)) {
            save();
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(saveFile)) {
            properties.load(input);
            for (String key : properties.stringPropertyNames()) {
                try {
                    if (key.startsWith("price.")) {
                        String priceKey = key.substring("price.".length());
                        int price = Integer.parseInt(properties.getProperty(key));
                        if (price >= 1 && price <= 64) PRICES.put(priceKey, price);
                    } else if (key.startsWith("upgrade.")) {
                        String upgradeKey = key.substring("upgrade.".length());
                        int level = Integer.parseInt(properties.getProperty(key));
                        if (level >= 0 && level <= 3) UPGRADES.put(upgradeKey, level);
                    } else if (key.startsWith("foodorders.")) {
                        UUID playerId = UUID.fromString(key.substring("foodorders.".length()));
                        int count = Integer.parseInt(properties.getProperty(key));
                        if (count >= 0) FOOD_ORDERS.put(playerId, count);
                    } else if (key.startsWith("drinkorders.")) {
                        UUID playerId = UUID.fromString(key.substring("drinkorders.".length()));
                        int count = Integer.parseInt(properties.getProperty(key));
                        if (count >= 0) DRINK_ORDERS.put(playerId, count);
                    } else if (key.startsWith("orders.")) {
                        UUID playerId = UUID.fromString(key.substring("orders.".length()));
                        int orders = Integer.parseInt(properties.getProperty(key));
                        if (orders >= 0) COMPLETED_ORDERS.put(playerId, orders);
                    } else if (key.startsWith("earnings.")) {
                        UUID playerId = UUID.fromString(key.substring("earnings.".length()));
                        int earnings = Integer.parseInt(properties.getProperty(key));
                        if (earnings >= 0) TOTAL_EARNINGS.put(playerId, earnings);
                    } else if (key.startsWith("expenses.")) {
                        UUID playerId = UUID.fromString(key.substring("expenses.".length()));
                        int expenses = Integer.parseInt(properties.getProperty(key));
                        if (expenses >= 0) TOTAL_EXPENSES.put(playerId, expenses);
                    } else if (key.startsWith("reputation.")) {
                        UUID playerId = UUID.fromString(key.substring("reputation.".length()));
                        int reputation = Integer.parseInt(properties.getProperty(key));
                        if (reputation >= 0) REPUTATION.put(playerId, Math.min(100, reputation));
                    } else {
                        UUID playerId = UUID.fromString(key);
                        int balance = Integer.parseInt(properties.getProperty(key));
                        if (balance >= 0) BALANCES.put(playerId, balance);
                    }
                } catch (IllegalArgumentException ignored) {
                    // Ignore malformed entries and continue loading other players.
                }
            }
        } catch (IOException exception) {
            System.err.println("[Tavern Mod] Could not load economy data: " + exception.getMessage());
        }
    }

    public static synchronized void save(MinecraftServer server) {
        if (saveFile == null) {
            saveFile = server.getWorldPath(LevelResource.ROOT).resolve("tavern-economy.properties");
        }
        save();
    }

    public static synchronized int balance(UUID playerId) {
        Integer current = BALANCES.get(playerId);
        if (current != null) return current;
        BALANCES.put(playerId, STARTING_BALANCE);
        save();
        return STARTING_BALANCE;
    }

    public static synchronized void recordOrder(UUID playerId, int amount, boolean food) {
        if (amount <= 0) return;
        COMPLETED_ORDERS.merge(playerId, 1, (oldValue, one) -> oldValue == Integer.MAX_VALUE ? oldValue : oldValue + one);
        TOTAL_EARNINGS.merge(playerId, amount, (oldValue, added) -> oldValue > Integer.MAX_VALUE - added ? Integer.MAX_VALUE : oldValue + added);
        (food ? FOOD_ORDERS : DRINK_ORDERS).merge(playerId, 1, (oldValue, one) -> oldValue == Integer.MAX_VALUE ? oldValue : oldValue + one);
        save();
    }

    /** Adds tip income without counting it as another menu order. */
    public static synchronized void recordTip(UUID playerId, int amount) {
        if (amount <= 0) return;
        TOTAL_EARNINGS.merge(playerId, amount, (oldValue, added) ->
            oldValue > Integer.MAX_VALUE - added ? Integer.MAX_VALUE : oldValue + added);
        save();
    }

    public static synchronized int completedOrders(UUID playerId) { return COMPLETED_ORDERS.getOrDefault(playerId, 0); }
    public static synchronized int foodOrders(UUID playerId) { return FOOD_ORDERS.getOrDefault(playerId, 0); }
    public static synchronized int drinkOrders(UUID playerId) { return DRINK_ORDERS.getOrDefault(playerId, 0); }
    public static synchronized int totalEarnings(UUID playerId) { return TOTAL_EARNINGS.getOrDefault(playerId, 0); }
    public static synchronized int totalExpenses(UUID playerId) { return TOTAL_EXPENSES.getOrDefault(playerId, 0); }
    public static synchronized int netProfit(UUID playerId) { return totalEarnings(playerId) - totalExpenses(playerId); }

    public static synchronized void recordExpense(UUID playerId, int amount) {
        if (amount <= 0) return;
        TOTAL_EXPENSES.merge(playerId, amount, (oldValue, added) ->
            oldValue > Integer.MAX_VALUE - added ? Integer.MAX_VALUE : oldValue + added);
        save();
    }

    public static synchronized boolean spend(UUID playerId, int amount) {
        if (amount <= 0) return false;
        int current = balance(playerId);
        if (current < amount) return false;
        BALANCES.put(playerId, current - amount);
        save();
        return true;
    }

    public static synchronized int drinkPrice(UUID playerId) {
        return PRICES.getOrDefault("drink." + playerId, 3);
    }

    public static synchronized int foodPrice(UUID playerId) {
        return PRICES.getOrDefault("food." + playerId, 5);
    }

    public static synchronized boolean changePrice(UUID playerId, String category, int delta) {
        if (!category.equals("food") && !category.equals("drink")) return false;
        String key = category + "." + playerId;
        int current = PRICES.getOrDefault(key, category.equals("food") ? 5 : 3);
        int updated = current + delta;
        if (updated < 1 || updated > 64 || delta == 0) return false;
        PRICES.put(key, updated);
        save();
        return true;
    }

    public static synchronized int upgradeLevel(UUID playerId, String upgrade) {
        return UPGRADES.getOrDefault(upgrade + "." + playerId, 0);
    }

    public static int upgradeCost(String upgrade, int currentLevel) {
        if (currentLevel < 0 || currentLevel >= 3) return -1;
        int base = switch (upgrade) {
            case "tables" -> 50;
            case "advertising" -> 75;
            case "kitchen" -> 100;
            case "cellar" -> 125;
            default -> -1;
        };
        return base < 0 ? -1 : base * (currentLevel + 1);
    }

    public static synchronized boolean purchaseUpgrade(UUID playerId, String upgrade) {
        int level = upgradeLevel(playerId, upgrade);
        int cost = upgradeCost(upgrade, level);
        if (cost < 0 || !spend(playerId, cost)) return false;
        UPGRADES.put(upgrade + "." + playerId, level + 1);
        recordExpense(playerId, cost);
        save();
        return true;
    }

    public static synchronized int fermentationTime(UUID playerId, int baseTicks) {
        int reductionPercent = upgradeLevel(playerId, "cellar") * 10;
        return Math.max(20 * 30, baseTicks * (100 - reductionPercent) / 100);
    }

    public static synchronized int foodOrderBonus(UUID playerId) {
        return upgradeLevel(playerId, "kitchen");
    }

    public static synchronized int visitorCapacityBonus(UUID playerId) {
        return upgradeLevel(playerId, "tables") * 2;
    }

    public static synchronized int arrivalInterval(UUID playerId, int baseInterval) {
        int reductionPercent = upgradeLevel(playerId, "advertising") * 10;
        return Math.max(300, baseInterval * (100 - reductionPercent) / 100);
    }

    public static synchronized int reputation(UUID playerId) {
        return REPUTATION.getOrDefault(playerId, 0);
    }

    public static synchronized int addReputation(UUID playerId, int amount) {
        if (amount <= 0) return reputation(playerId);
        int updated = (int) Math.min(100L, (long) reputation(playerId) + amount);
        REPUTATION.put(playerId, updated);
        save();
        return updated;
    }

    public static synchronized int loseReputation(UUID playerId, int amount) {
        if (amount <= 0) return reputation(playerId);
        int updated = Math.max(0, reputation(playerId) - amount);
        REPUTATION.put(playerId, updated);
        save();
        return updated;
    }

    public static String reputationLevel(int reputation) {
        if (reputation >= 80) return "Легендарная";
        if (reputation >= 50) return "Знаменитая";
        if (reputation >= 25) return "Популярная";
        if (reputation >= 10) return "Уютная";
        return "Начинающая";
    }

    public static synchronized boolean transfer(UUID from, UUID to, int amount) {
        if (amount <= 0 || from.equals(to)) return false;

        int senderBalance = balance(from);
        int recipientBalance = balance(to);
        if (senderBalance < amount || recipientBalance > Integer.MAX_VALUE - amount) return false;

        BALANCES.put(from, senderBalance - amount);
        BALANCES.put(to, recipientBalance + amount);
        save();
        return true;
    }

    public static synchronized boolean give(UUID playerId, int amount) {
        if (amount <= 0) return false;

        int current = balance(playerId);
        if (current > Integer.MAX_VALUE - amount) return false;

        BALANCES.put(playerId, current + amount);
        save();
        return true;
    }

    private static void save() {
        if (saveFile == null) return;

        Properties properties = new Properties();
        BALANCES.forEach((playerId, balance) ->
            properties.setProperty(playerId.toString(), Integer.toString(balance)));
        REPUTATION.forEach((playerId, reputation) ->
            properties.setProperty("reputation." + playerId, Integer.toString(reputation)));
        COMPLETED_ORDERS.forEach((playerId, orders) -> properties.setProperty("orders." + playerId, Integer.toString(orders)));
        TOTAL_EARNINGS.forEach((playerId, earnings) -> properties.setProperty("earnings." + playerId, Integer.toString(earnings)));
        TOTAL_EXPENSES.forEach((playerId, expenses) -> properties.setProperty("expenses." + playerId, Integer.toString(expenses)));
        FOOD_ORDERS.forEach((playerId, count) -> properties.setProperty("foodorders." + playerId, Integer.toString(count)));
        DRINK_ORDERS.forEach((playerId, count) -> properties.setProperty("drinkorders." + playerId, Integer.toString(count)));
        UPGRADES.forEach((key, level) -> properties.setProperty("upgrade." + key, Integer.toString(level)));
        PRICES.forEach((key, price) -> properties.setProperty("price." + key, Integer.toString(price)));

        Path temporaryFile = saveFile.resolveSibling(saveFile.getFileName() + ".tmp");
        try {
            Files.createDirectories(saveFile.getParent());
            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                properties.store(output, "Tavern Mod player balances");
            }
            try {
                Files.move(temporaryFile, saveFile,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporaryFile, saveFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            System.err.println("[Tavern Mod] Could not save economy data: " + exception.getMessage());
        }
    }
}