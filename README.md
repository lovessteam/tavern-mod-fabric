# Tavern Mod 3.0

**Язык / Language:** [Русский](#русский) · [English](#english)

## Русский

Tavern Mod 3.0 — Fabric-мод для Minecraft Java Edition 26.3 о создании и развитии собственной таверны. Основа рассчитана на одиночную игру и мультиплеерные серверы.

### Уже реализовано
- Предметы: тавернная монета, деревянная кружка, эль, сидр, медовуха, стаут, лагер, портер, красное и ягодное вино, ром, виски, водка, вишнёвый ликёр, Егермейстер и тавернное рагу.
- Добавлены верстачные рецепты для всех 13 алкогольных напитков: используются пшеница, яблоки, ягоды, мёд, сахар, картофель и другие ванильные ингредиенты.
- Бочка для брожения: размещаемый блок с ванильной моделью бочки; при взаимодействии воспроизводится звук открытия. Бочка доступна во вкладке функциональных блоков творческого режима.
- Предметы таверны добавлены в подходящие вкладки творческого режима: еда и напитки, ингредиенты.
- Рецепт бочки: 6 дубовых досок и 2 железных слитка (расположить железо по центру верхнего и нижнего ряда, доски — по бокам во всех трёх рядах).
- Звук посетителя, делающего глоток, и субтитры для звуков таверны.
- `/tavern balance` — посмотреть баланс.
- `/tavern pay <игрок> <сумма>` — перевести монеты другому игроку.
- `/tavern give <игрок> <сумма>` — выдать монеты (оператор).
- Серверное сохранение балансов в `tavern-economy.properties` в папке мира.
- Клавиша `O` открывает базовое меню таверны.
- Прототип посетителей: ищут подходящие места (ступеньки рядом со столом), подходят, садятся, делают жест питья кружкой и уходят примерно через две минуты.

### Команды посетителей
Операторские команды:
- `/tavern visitors spawn <количество>` — создать от 1 до 12 посетителей рядом с игроком.
- `/tavern visitors clear` — удалить созданных модом посетителей в области примерно 32 блока вокруг игрока.

### Что пока не готово
- Меню — каркас с вкладками «Напитки», «Еда» и «Гости», пока без рецептов, заказов и торговли.
- Посетители — ранний прототип: поиск места основан на простой проверке блоков, движение без полноценного pathfinding; требуется проверка в игре.
- Напитки и еда зарегистрированы как предметы, но приготовление, брожение в бочке и употребление ещё не реализованы.
- Системы работников не будет: развитие строится вокруг посетителей, таверны, торговли и заказов.

### План развития
- Дубовая бочка с тёмными металлическими обручами, латунным краном и отдельной крышкой.
- Брожение напитков по времени, рецепты, качество и розлив.
- Кухня и приготовление еды.
- Заказы посетителей, оплата, репутация и популярность таверны.
- Улучшения заведения и серверная торговля.
- Более естественное поведение и анимации посетителей.
- Ванильный GUI: тёплое дерево, коричневые оттенки, чёткая пиксельная графика.

### Сборка
Требуется JDK 25 и Gradle 9.8.0:
```bash
gradle build
```
GitHub Actions собирает мод при push и pull request. Успешная сборка загружает артефакт `tavern-1.0.0-fabric.jar`. GitHub Release создаётся при push тега `v*`.

## English

Tavern Mod 3.0 is a Fabric mod for Minecraft Java 26.3 about building and developing your own tavern.

### Implemented
- Tavern coin, wooden mug, ale, cider, mead, stout, lager, porter, red and berry wine, rum, whiskey, vodka, cherry liqueur, Jägermeister and tavern stew items.
- Shapeless crafting recipes for all 13 alcoholic drinks using vanilla ingredients.
- `/tavern balance`, `/tavern pay <player> <amount>`, and operator-only `/tavern give <player> <amount>`.
- Server-side balance persistence in `tavern-economy.properties` in the world save folder.
- Press `O` to open the basic tavern menu.
- Placeable fermentation barrel with a vanilla barrel model and an opening sound; available in the Functional Blocks creative tab.
- Tavern items are listed in the appropriate Food & Drinks and Ingredients creative tabs.
- Barrel recipe: 6 oak planks and 2 iron ingots (iron in the center of the top and bottom rows, planks in the side slots of all three rows).
- Visitor sipping sound and tavern sound subtitles.
- Visitor prototype: visitors look for stair-block seats beside a solid table-like block, approach, sit, gesture with a mug and leave after roughly two minutes.
- Operator commands: `/tavern visitors spawn <count>` (1–12) and `/tavern visitors clear` (within roughly 32 blocks).

### Not implemented yet
- The menu is a shell; recipes, orders and trading are not connected.
- Visitor movement uses simple positioning rather than full pathfinding and still needs in-game testing.
- Food/drink crafting, actual barrel fermentation and consumption are not implemented.
- There will be no hireable staff system; development focuses on visitors and tavern management.

### Roadmap
- Oak fermentation barrel with dark metal hoops, brass tap and separate lid.
- Timed fermentation, recipes, quality and bottling.
- Cooking, visitor orders, payments, reputation, tavern upgrades and multiplayer trading.
- More natural visitor behavior and a vanilla-inspired warm wood/pixel-art GUI.

### Building
Requires JDK 25 and Gradle 9.8.0:
```bash
gradle build
```
GitHub Actions builds on pushes and pull requests and uploads `tavern-1.0.0-fabric.jar` as an artifact. A GitHub Release is created when a `v*` tag is pushed.

**Mod ID:** `tavern` · **Minecraft:** Java 26.3 · **Fabric Loader:** 0.20.1+ · **Java:** 25


### Additional alcoholic drinks / Новые алкогольные напитки

The creative inventory includes stout, lager, porter, red wine, berry wine, rum, whiskey, vodka, cherry liqueur and Jägermeister. Shapeless crafting recipes now exist for all 13 alcoholic drinks. They are crafting prototypes for now; timed fermentation, custom bottle textures and drinking effects are not implemented yet.

В творческом инвентаре доступны стаут, лагер, портер, красное и ягодное вино, ром, виски, водка, вишнёвый ликёр и Егермейстер. Для всех 13 алкогольных напитков добавлены верстачные рецепты из ванильных ингредиентов. Пока это обычные рецепты крафта: брожение по времени, собственные текстуры бутылок и эффекты употребления ещё не реализованы.
