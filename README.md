# Tavern Mod 3.0

**Язык / Language:** [Русский](#русский) · [English](#english)

---

## Русский

Tavern Mod 3.0 — мод для Minecraft Java на Fabric, посвящённый созданию и развитию собственной таверны. Проект рассчитан на одиночную игру и совместную игру на сервере.

### Что уже есть в прототипе

- Регистрация предметов: тавернная монета, деревянная кружка, эль, сидр, медовуха и тавернное рагу.
- Команда `/tavern balance` — показывает баланс игрока.
- Команда `/tavern pay <игрок> <сумма>` — переводит монеты другому игроку.
- Команда `/tavern give <игрок> <сумма>` — выдаёт монеты; доступна операторам сервера.
- Экономические команды выполняются на стороне сервера.

### Важно: ограничения текущей версии

Это ранний прототип, а не законченный мод. Балансы пока хранятся только в памяти сервера и сбрасываются после его перезапуска. Не используйте эту версию для постоянной экономики на действующем сервере.

Пока не реализованы:
- сохранение балансов в мире и журнал транзакций;
- интерфейс таверны и торговля через GUI;
- бочка для брожения и рецепты напитков;
- заказы, персонал, посетители и NPC;
- репутация таверны и полноценная система развития.

### Сборка

Требуется JDK 25 и совместимая с указанной версией Fabric Loom версия Gradle.

```bash
gradle build
```

Скрипты Gradle Wrapper и файл wrapper JAR пока не добавлены. Можно использовать установленный Gradle подходящей версии.

### Технологии

- Minecraft Java Edition 26.3
- Fabric Loader 0.20.1
- Java 25
- Mod ID: `tavern`

---

## English

Tavern Mod 3.0 is a Fabric mod for Minecraft Java focused on building and running your own tavern. The project is intended for both single-player and multiplayer servers.

### Currently implemented

- Registers tavern-themed items: tavern coin, wooden mug, ale, cider, mead and tavern stew.
- `/tavern balance` — displays a player's balance.
- `/tavern pay <player> <amount>` — transfers coins to another player.
- `/tavern give <player> <amount>` — grants coins; available to server operators.
- Economy commands are executed server-side.

### Important: current limitations

This is an early prototype, not a finished mod. Wallet balances are currently stored only in server memory and reset when the server restarts. Do not use this version for a persistent economy on a live server.

Not implemented yet:
- world-save persistence and transaction history;
- tavern interface and GUI-based trading;
- fermentation barrel and drink recipes;
- orders, staff, visitors and NPCs;
- tavern reputation and a complete progression system.

### Building

Requires JDK 25 and a Gradle version compatible with the configured Fabric Loom release.

```bash
gradle build
```

The Gradle Wrapper scripts and wrapper JAR have not been added yet. You can use a compatible Gradle installation.

### Technologies

- Minecraft Java Edition 26.3
- Fabric Loader 0.20.1
- Java 25
- Mod ID: `tavern`

---

## License

See [LICENSE](LICENSE).
