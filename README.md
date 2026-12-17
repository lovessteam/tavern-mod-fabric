# Tavern Mod 3.0

**Язык / Language:** [Русский](#русский) · [English](#english)

## Русский

Tavern Mod — мод для Minecraft Java Edition 26.3 на Fabric и Java 25. Позволяет развивать собственную таверну в одиночной игре и на мультиплеерном сервере.

### Реализовано
- Тавернные монеты и серверная экономика с сохранением балансов в папке мира.
- Команды: `/tavern balance`, `/tavern pay <игрок> <сумма>`, `/tavern give <игрок> <сумма>` (оператор), `/tavern reputation`, `/tavern menu`.
- Бочка для брожения и система выдержки красного и ягодного вина с разливом в бутылку.
- Виноградный куст и виноград.
- Напитки: эль, сидр, медовуха, стаут, лагер, портер, красное и ягодное вино, ром, виски, водка, вишнёвый ликёр и Егермейстер.
- Еда: тавернное рагу, мясной пирог, ягодный пирог и медовый хлеб; добавлены рецепты крафта.
- Посетители: автоматическое появление с учётом репутации, поиск свободных мест, посадка, заказы, приём еды и напитков, оплата и рост репутации.
- Команды оператора: `/tavern visitors spawn <количество>` (1–12) и `/tavern visitors clear`.
- Вещи мода размещены в подходящих вкладках творческого инвентаря; добавлены русская и английская локализации.

### Экономика и посетители
- За заказ напитка начисляется 3 монеты, за еду — 5 монет.
- За выполненный заказ владелец таверны получает 1 очко репутации.
- С ростом репутации увеличивается частота появления гостей и максимальное количество одновременно активных посетителей.
- Посетители используют ступеньки как места для сидения; рядом должно быть свободное пространство.

### Известные ограничения
- Для предметов пока используются временные модели на основе ванильных текстур. Уникальный пиксель-арт 32×32 для еды, напитков и бочки ещё предстоит добавить.
- Передвижение посетителей пока упрощённое, без полноценного поиска пути; поведение и посадку нужно проверить в реальном клиенте Minecraft.
- Интерфейс управления таверной пока базовый; полноценный экран управления, рецепты кухни в отдельном интерфейсе, улучшения заведения и расширенная торговля остаются в плане.
- Визуальные и игровые изменения требуют финального тестирования на выделенном сервере и клиенте Minecraft 26.3.

### Сборка
Требуется JDK 25 и Gradle 9.8.0:
```bash
gradle build
```
GitHub Actions автоматически собирает мод при push и pull request. Успешная сборка публикует артефакт `tavern-1.0.0-fabric.jar`.

## English

Tavern Mod is a Fabric mod for Minecraft Java Edition 26.3 (Java 25) about building and managing a tavern in single-player or multiplayer.

### Implemented
- Tavern coins and server-side economy with world-save persistence.
- Commands: `/tavern balance`, `/tavern pay <player> <amount>`, operator-only `/tavern give <player> <amount>`, `/tavern reputation`, and `/tavern menu`.
- Fermentation barrel with timed red and berry wine fermentation and bottling.
- Grape bush and grapes.
- Drinks: ale, cider, mead, stout, lager, porter, red and berry wine, rum, whiskey, vodka, cherry liqueur and Jägermeister.
- Food: tavern stew, meat pie, berry tart and honey bread, with crafting recipes.
- Visitors spawn automatically based on reputation, find seats, sit, order food or drinks, receive served items, pay, and improve tavern reputation.
- Operator commands: `/tavern visitors spawn <count>` (1–12) and `/tavern visitors clear`.
- Creative inventory entries and Russian/English translations.

### Economy and visitors
- Drink orders pay 3 coins; food orders pay 5.
- Each completed order grants 1 reputation point.
- Higher reputation increases visitor arrival frequency and the active visitor limit.
- Visitors use stair blocks as seats and need clear space nearby.

### Known limitations
- Item models currently reuse vanilla textures. Custom 32×32 pixel-art textures for food, drinks and the barrel are still pending.
- Visitor movement is simplified and does not use full pathfinding; seating and behavior still need testing in a real Minecraft client.
- The tavern management interface is currently basic. A full management screen, dedicated kitchen interface, venue upgrades and expanded trading remain planned.
- Final testing on a Minecraft 26.3 client and dedicated server is still required.

### Building
Requires JDK 25 and Gradle 9.8.0:
```bash
gradle build
```
GitHub Actions builds on every push and pull request and publishes the `tavern-1.0.0-fabric.jar` artifact on successful builds.

**Mod ID:** `tavern` · **Minecraft:** Java 26.3 · **Fabric Loader:** 0.20.1+ · **Java:** 25
