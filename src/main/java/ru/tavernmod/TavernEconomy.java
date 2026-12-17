package ru.tavernmod;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Server-side wallet storage.
 *
 * Current prototype keeps balances in memory; they reset when the server stops.
 * Persistence will be added with the mod's world-save data layer.
 */
public final class TavernEconomy {
    public static final int STARTING_BALANCE = 25;
    private static final ConcurrentMap<UUID, Integer> BALANCES = new ConcurrentHashMap<>();

    private TavernEconomy() {}

    public static int balance(UUID playerId) {
        return BALANCES.computeIfAbsent(playerId, ignored -> STARTING_BALANCE);
    }

    public static synchronized boolean transfer(UUID from, UUID to, int amount) {
        if (amount <= 0 || from.equals(to)) return false;
        int senderBalance = balance(from);
        if (senderBalance < amount) return false;
        BALANCES.put(from, senderBalance - amount);
        BALANCES.put(to, Math.addExact(balance(to), amount));
        return true;
    }

    public static synchronized boolean give(UUID playerId, int amount) {
        if (amount <= 0) return false;
        BALANCES.put(playerId, Math.addExact(balance(playerId), amount));
        return true;
    }
}
