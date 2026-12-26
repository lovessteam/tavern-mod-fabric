# Tavern Mod 3.0.4

**Язык / Language:** [Русский](#русский) · [English](#english)

[![Скачать последнюю версию](https://img.shields.io/badge/Скачать-мод%20(.jar)-brightgreen?style=for-the-badge)](https://github.com/lovessteam/tavern-mod-fabric/releases/latest/download/tavern-latest-fabric.jar)  
[Все версии и изменения](https://github.com/lovessteam/tavern-mod-fabric/releases)

## Русский

Tavern Mod — мод для Minecraft Java Edition 26.3 на Fabric и Java 25. Позволяет развивать собственную таверну в одиночной игре и на мультиплеерном сервере.

### Реализовано
- Тавернные монеты и серверная экономика с сохранением балансов в папке мира.
- Команды: `/tavern balance`, `/tavern pay <игрок> <сумма>`, `/tavern give <игрок> <сумма>` (оператор), `/tavern reputation`, `/tavern stats`, `/tavern menu`, `/tavern shop list`, `/tavern shop buy <ингредиент> <количество>`, `/tavern upgrades list`, `/tavern upgrades buy <tables|advertising|kitchen|cellar>`.
- Бочка для брожения: красное/ягодное вино (3 виноградины/светящиеся ягоды), сидр (3 яблока) и медовуха (3 соты); напитки выдерживаются 2 минуты и разливаются в бутылку.
- Виноградный куст и виноград.
- Напитки: эль, сидр, медовуха, стаут, лагер, портер, красное и ягодное вино, ром, виски, водка, вишнёвый ликёр и Егермейстер; отдельно добавлен безалкогольный Red Bull с эффектами скорости и спешки.
- Еда: тавернное рагу, мясной пирог, ягодный пирог и медовый хлеб; добавлены рецепты крафта.
- Посетители: автоматическое появление с учётом репутации и улучшений, поиск свободных мест и маршрута по свободным клеткам пола, посадка, заказы, приём еды и напитков, оплата и рост репутации.
- Магазин ингредиентов: покупка мяса, овощей, пшеницы, яиц, ягод, сахара, хлеба, мёда, бутылок и винограда за тавернные монеты; купленные продукты попадают в инвентарь и расходуются обычными рецептами крафта.
- Улучшения таверны (сохранение в мире): столики увеличивают лимит гостей, реклама ускоряет их появление, улучшенная кухня повышает оплату заказов еды, погреб ускоряет брожение на 10% за уровень.
- Команды оператора: `/tavern visitors spawn <количество>` (1–12) и `/tavern visitors clear`.
- Клиентское меню таверны открывается клавишей **O**; в нём доступны баланс, репутация, статистика, меню с настройкой цен напитков и еды, магазин ингредиентов с выбором количества (1–64), улучшения с отображением стоимости и управление посетителями. Действия выполняются сервером и синхронизируют обновлённые данные.
- Новые предметы и механики: дикая трава и сбор листьев, косяк, ЛСД, кальян, волшебная соль для тавернного стола, двойной стакан, кодеин, Sprite и Лин; добавлены рецепты и эффекты предметов.
- Для ЛСД, Лина, Sprite, кодеина и двойного стакана добавлены отдельные текстуры предметов.
- Все предметы и блоки мода собраны в отдельной вкладке творческого инвентаря «Таверна»; добавлены русская и английская локализации.
- Добавлен собственный пиксель-арт: отдельный атлас реалистичных спрайтов напитков с бутылками и банкой Red Bull; модели предметов подключены к соответствующим участкам атласа.

### Экономика и посетители
- Базовые цены по умолчанию: напитки — 3 монеты, еда — 5 монет. В меню клавишей **O** владелец может менять обе цены кнопками; диапазон — 1–64 монеты, цены сохраняются отдельно для каждого игрока/владельца таверны.
- За выполненный заказ владелец таверны получает 1 очко репутации.
- С ростом репутации увеличивается частота появления гостей и максимальное количество одновременно активных посетителей.
- Посетители используют ступеньки как места для сидения; рядом должно быть свободное пространство.

### Известные ограничения
- Новые текстуры и модели подключены, но их внешний вид, UV-развёртку и поведение в руке/инвентаре нужно подтвердить в реальном клиенте Minecraft; возможны дальнейшие визуальные правки.
- Передвижение посетителей пока упрощённое, без полноценного поиска пути; поведение и посадку нужно проверить в реальном клиенте Minecraft.
- Меню реализовано отдельным экраном, но его удобство и масштабирование нужно проверить на разных разрешениях; полноценная клиентская проверка ещё не проводилась.
- Визуальные и игровые изменения требуют финального тестирования на выделенном сервере и клиенте Minecraft 26.3.

### Скачать мод
Нажми на большую кнопку **«Скачать мод (.jar)»** вверху этой страницы. Скачается готовый Fabric-файл `tavern-latest-fabric.jar`. Установи Fabric Loader для Minecraft 26.3 и помести JAR в папку `mods`.

[Скачать Tavern Mod (.jar)](https://github.com/lovessteam/tavern-mod-fabric/releases/latest/download/tavern-latest-fabric.jar) · [Посмотреть все версии](https://github.com/lovessteam/tavern-mod-fabric/releases)

### Сборка
Требуется JDK 25 и Gradle 9.8.0:
```bash
gradle build
```
GitHub Actions автоматически собирает мод при push и pull request. Успешная сборка основной ветки автоматически обновляет загрузку в GitHub Releases: `tavern-latest-fabric.jar`.

## English

Tavern Mod is a Fabric mod for Minecraft Java Edition 26.3 (Java 25) about building and managing a tavern in single-player or multiplayer.

### Implemented
- Tavern coins and server-side economy with world-save persistence.
- Commands: `/tavern balance`, `/tavern pay <player> <amount>`, operator-only `/tavern give <player> <amount>`, `/tavern reputation`, `/tavern stats`, and `/tavern menu`.
- Fermentation barrel for red/berry wine (3 grapes/glow berries), cider (3 apples), and mead (3 honeycombs), with two-minute aging and bottling.
- Grape bush and grapes.
- Drinks: ale, cider, mead, stout, lager, porter, red and berry wine, rum, whiskey, vodka, cherry liqueur, Jägermeister and non-alcoholic Red Bull energy drink.
- Food: tavern stew, meat pie, berry tart and honey bread, with crafting recipes.
- Visitors spawn automatically based on reputation, find seats, sit, order food or drinks, receive served items, pay, and improve tavern reputation.
- Operator commands: `/tavern visitors spawn <count>` (1–12) and `/tavern visitors clear`.
- Open the standalone tavern screen with **O** for balance, reputation, statistics with separate food/drink order counts, adjustable food/drink prices, an ingredient shop with quantity selection (1–64), an active order queue with cancellation, revenue/expense/net profit statistics, upgrade costs and visitor controls. Actions are handled server-side and updated data is synchronized to the client.
- New items and mechanics: wild herb plants and leaf harvesting, joint, LSD, hookah, magic salt for the tavern table, double cup, codeine, Sprite and Lean, with recipes and item effects.
- Dedicated item textures for LSD, Lean, Sprite, codeine and the double cup.
- Creative inventory entries and Russian/English translations.
- Custom pixel art: standalone 32×32 PNG textures for coins, mugs, drink bottles, food, a tap-equipped fermentation barrel and all four grape growth stages; item and block models use the mod textures.

### Economy and visitors
- Default prices are 3 coins for drinks and 5 for food. Owners can change both prices from the **O** menu; the allowed range is 1–64 coins and values persist per owner.
- Each completed order grants 1 reputation point.
- Higher reputation increases visitor arrival frequency and the active visitor limit.
- Visitors use stair blocks as seats and need clear space nearby.

### Known limitations
- Custom textures and models are connected, but their appearance, UV mapping and held/inventory rendering still need confirmation in a real Minecraft client; visual refinements may be needed.
- Visitor movement is simplified and does not use full pathfinding; seating and behavior still need testing in a real Minecraft client.
- The separate menu screen still needs usability and resolution testing; it has not yet been verified in a live Minecraft client.
- Final testing on a Minecraft 26.3 client and dedicated server is still required.

### Download
Use the **Download mod (.jar)** button at the top of this page to get the latest ready-to-install Fabric JAR. Install Fabric Loader for Minecraft 26.3 and place the JAR in your `mods` folder.

[Download Tavern Mod (.jar)](https://github.com/lovessteam/tavern-mod-fabric/releases/latest/download/tavern-latest-fabric.jar) · [All releases](https://github.com/lovessteam/tavern-mod-fabric/releases)

### Building
Requires JDK 25 and Gradle 9.8.0:
```bash
gradle build
```
GitHub Actions builds on every push and pull request; successful builds on `main` update the latest downloadable JAR in GitHub Releases.

**Mod ID:** `tavern` · **Minecraft:** Java 26.3 · **Fabric Loader:** 0.20.1+ · **Java:** 25
