# Tavern Mod 3.0

**Язык / Language:** [Русский](#русский) · [English](#english)

---

## Русский

Tavern Mod 3.0 — мод для Minecraft Java на Fabric о создании и развитии собственной таверны. Проект рассчитан на одиночную игру и совместные серверы.

### Реализовано в текущем прототипе

- Регистрация предметов: тавернная монета, деревянная кружка, эль, сидр, медовуха и тавернное рагу.
- `/tavern balance` — показывает баланс игрока.
- `/tavern pay <игрок> <сумма>` — переводит монеты другому игроку.
- `/tavern give <игрок> <сумма>` — выдаёт монеты; команда доступна операторам.
- Балансы хранятся в файле `tavern-economy.properties` в папке сохранения мира, загружаются при запуске сервера и сохраняются после изменений и при остановке.
- Экономические операции выполняются на серверной стороне; клиент не задаёт себе баланс.

### Пока не реализовано

- Бочка для брожения как полноценный блок с моделью, текстурой и GUI.
- Рецепты напитков и система времени/стадий ферментации.
- Интерфейс таверны, торговля и доска заказов.
- Персонал, посетители и NPC.
- Репутация таверны, найм и развитие заведения.
- История транзакций и административная настройка экономики.

### Сборка

Требуется JDK 25 и Gradle 9.2.1:

```bash
gradle build
```

GitHub Actions автоматически запускает сборку при push и pull request. Успешная сборка ещё не подтверждена до завершения CI.

### Технологии

- Minecraft Java Edition 26.3
- Fabric Loader 0.20.1
- Java 25
- Mod ID: `tavern`

---

## English

Tavern Mod 3.0 is a Fabric mod for Minecraft Java about building and running your own tavern. It is intended for both single-player and multiplayer servers.

### Implemented in the current prototype

- Registers tavern-themed items: tavern coin, wooden mug, ale, cider, mead and tavern stew.
- `/tavern balance` — displays a player's balance.
- `/tavern pay <player> <amount>` — transfers coins to another player.
- `/tavern give <player> <amount>` — grants coins; available to server operators.
- Balances are stored in `tavern-economy.properties` in the world save directory, loaded when the server starts, and saved after changes and during shutdown.
- Economy operations run server-side; clients cannot set their own balance.

### Not implemented yet

- A complete fermentation barrel block with model, texture and GUI.
- Drink recipes and timed fermentation stages.
- Tavern interface, trading and an order board.
- Staff, visitors and NPCs.
- Tavern reputation, hiring and business progression.
- Transaction history and economy administration settings.

### Building

Requires JDK 25 and Gradle 9.2.1:

```bash
gradle build
```

GitHub Actions runs the build on pushes and pull requests. A successful build has not yet been confirmed until CI finishes.

### Technologies

- Minecraft Java Edition 26.3
- Fabric Loader 0.20.1
- Java 25
- Mod ID: `tavern`

---

## License

See [LICENSE](LICENSE).
