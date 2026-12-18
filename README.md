# Tavern Mod 3.0

**Язык / Language:** [Русский](#русский) · [English](#english)

## Русский

Tavern Mod — мод для Minecraft Java Edition 26.3 на Fabric и Java 25. Позволяет развивать собственную таверну в одиночной игре и на мультиплеерном сервере.

### Реализовано
- Тавернные монеты и серверная экономика с сохранением балансов в папке мира.
- Команды: `/tavern balance`, `/tavern pay <игрок> <сумма>`, `/tavern give <игрок> <сумма>` (оператор), `/tavern reputation`, `/tavern stats`, `/tavern menu`.
- Бочка для брожения и система выдержки красного и ягодного вина с разливом в бутылку.
- Виноградный куст и виноград.
- Напитки: эль, сидр, медовуха, стаут, лагер, портер, красное и ягодное вино, ром, виски, водка, вишнёвый ликёр и Егермейстер.
- Еда: тавернное рагу, мясной пирог, ягодный пирог и медовый хлеб; добавлены рецепты крафта.
- Посетители: автоматическое появление с учётом репутации, поиск свободных мест, посадка, заказы, приём еды и напитков, оплата и рост репутации.
- Команды оператора: `/tavern visitors spawn <количество>` (1–12) и `/tavern visitors clear`.
- Клиентское меню таверны открывается клавишей **O**; в нём доступны баланс, репутация, статистика, меню заказов и команды управления посетителями (последние две команды требуют права оператора).
- Вещи мода размещены в подходящих вкладках творческого инвентаря; добавлены русская и английская локализации.
- Добавлен собственный пиксель-арт: отдельные PNG 32×32 для монет, кружек, бутылок напитков, еды, бочки с краном и четырёх стадий роста винограда; модели предметов и блоков подключены напрямую к текстурам мода.

### Экономика и посетители
- За заказ напитка начисляется 3 монеты, за еду — 5 монет.
- За выполненный заказ владелец таверны получает 1 очко репутации.
- С ростом репутации увеличивается частота появления гостей и максимальное количество одновременно активных посетителей.
- Посетители используют ступеньки как места для сидения; рядом должно быть свободное пространство.

### Известные ограничения
- Новые текстуры и модели подключены, но их внешний вид, UV-развёртку и поведение в руке/инвентаре нужно подтвердить в реальном клиенте Minecraft; возможны дальнейшие визуальные правки.
- Передвижение посетителей пока упрощённое, без полноценного поиска пути; поведение и посадку нужно проверить в реальном клиенте Minecraft.
- Экран управления пока служит панелью быстрых команд; полноценные данные и управление меню/ценами, рецепты кухни в отдельном интерфейсе, улучшения заведения и расширенная торговля остаются в плане.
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
- Commands: `/tavern balance`, `/tavern pay <player> <amount>`, operator-only `/tavern give <player> <amount>`, `/tavern reputation`, `/tavern stats`, and `/tavern menu`.
- Fermentation barrel with timed red and berry wine fermentation and bottling.
- Grape bush and grapes.
- Drinks: ale, cider, mead, stout, lager, porter, red and berry wine, rum, whiskey, vodka, cherry liqueur and Jägermeister.
- Food: tavern stew, meat pie, berry tart and honey bread, with crafting recipes.
- Visitors spawn automatically based on reputation, find seats, sit, order food or drinks, receive served items, pay, and improve tavern reputation.
- Operator commands: `/tavern visitors spawn <count>` (1–12) and `/tavern visitors clear`.
- Open the client tavern menu with **O** for quick access to balance, reputation, statistics, the order menu and visitor controls (the visitor commands require operator permissions).
- Creative inventory entries and Russian/English translations.
- Custom pixel art: standalone 32×32 PNG textures for coins, mugs, drink bottles, food, a tap-equipped fermentation barrel and all four grape growth stages; item and block models use the mod textures.

### Economy and visitors
- Drink orders pay 3 coins; food orders pay 5.
- Each completed order grants 1 reputation point.
- Higher reputation increases visitor arrival frequency and the active visitor limit.
- Visitors use stair blocks as seats and need clear space nearby.

### Known limitations
- Custom textures and models are connected, but their appearance, UV mapping and held/inventory rendering still need confirmation in a real Minecraft client; visual refinements may be needed.
- Visitor movement is simplified and does not use full pathfinding; seating and behavior still need testing in a real Minecraft client.
- The screen currently acts as a quick-command panel; live management of menu/prices, a dedicated kitchen interface, venue upgrades and expanded trading remain planned.
- Final testing on a Minecraft 26.3 client and dedicated server is still required.

### Building
Requires JDK 25 and Gradle 9.8.0:
```bash
gradle build
```
GitHub Actions builds on every push and pull request and publishes the `tavern-1.0.0-fabric.jar` artifact on successful builds.

**Mod ID:** `tavern` · **Minecraft:** Java 26.3 · **Fabric Loader:** 0.20.1+ · **Java:** 25
