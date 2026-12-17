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
    private static Path saveFile;

    private TavernEconomy() {}

    public static synchronized void load(MinecraftServer server) {
        saveFile = server.getWorldPath(LevelResource.ROOT).resolve("tavern-economy.properties");
        BALANCES.clear();

        if (!Files.exists(saveFile)) {
            save();
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(saveFile)) {
            properties.load(input);
            for (String key : properties.stringPropertyNames()) {
                try {
                    UUID playerId = UUID.fromString(key);
                    int balance = Integer.parseInt(properties.getProperty(key));
                    if (balance >= 0) BALANCES.put(playerId, balance);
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