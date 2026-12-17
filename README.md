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

### Планируемый игровой функционал

- Бочка для брожения: добавление ингредиентов, стадии ферментации, время приготовления, качество напитка и розлив по кружкам/бутылкам.
- Рецепты эля, сидра, медовухи, ягодного вина, пива и фирменных напитков.
- Кухня и приготовление еды: рагу, супы, хлеб, жареное мясо, пироги и другие блюда.
- Посетители-NPC, которые приходят в таверну, занимают свободные места, сидят за столами, держат кружки, пьют и едят, общаются и затем уходят.
- Количество посетителей зависит от популярности таверны; поведение посетителей должно создавать ощущение живого, заполненного заведения.
- Никакой системы работников: не будет нанимаемых барменов, поваров, официантов, уборщиков или управляющих, а также зарплат персонала.
- Управление таверной, торговля, цены, доска заказов и задания от посетителей.
- Баланс таверны, репутация, развитие заведения, улучшения и торговля между игроками.
- Мультиплеерная серверная экономика и сохранение данных.

### Стиль интерфейса

Интерфейс должен выглядеть как привычное окно инвентаря Minecraft, без перегруженного фэнтезийного оформления:

- Компоновка в духе стандартного Minecraft GUI: чёткие слоты, простые кнопки и понятные подписи.
- Тёплая палитра дерева и коричневых оттенков, аккуратные золотистые/металлические акценты.
- Пиксельная графика в стиле Minecraft, согласованная с ванильными текстурами.
- Простые и читаемые окна для бочки, рецептов, торговли, заказов и управления таверной.
- Единый визуальный стиль во всех меню.

### Команды посетителей (оператор)

- `/tavern visitors spawn <количество>` — создать от 1 до 12 посетителей рядом с собой.
- `/tavern visitors clear` — удалить созданных модом посетителей в радиусе 32 блоков.
- Клавиша `O` — открыть меню таверны.

Посетители пока являются неподвижными NPC-заготовками. Они не ищут столы автоматически и не воспроизводят полноценную анимацию питья. Меню пока является визуальным каркасом: вкладки не подключены к системе рецептов или заказов.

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

### Planned gameplay

- Fermentation barrel with ingredients, timed fermentation stages, drink quality and bottling into mugs or bottles.
- Recipes for ale, cider, mead, berry wine, beer and signature drinks.
- Cooking and food recipes, including stew, soup, bread, roasted meat and pies.
- Visitor NPCs that enter the tavern, take available seats, sit at tables with mugs, eat, drink, socialize and eventually leave.
- Visitor numbers scale with tavern popularity; their activity should make the tavern feel lively and occupied.
- No staff system: no hireable bartenders, cooks, waiters, cleaners or managers, and no staff wages.
- Tavern management, trading, pricing, an order board and visitor requests.
- Tavern balance, reputation, progression, upgrades and player-to-player trade.
- Server-authoritative multiplayer economy and persistent data.

### Interface style

The interface should resemble a familiar Minecraft inventory screen rather than an ornate fantasy menu:

- Standard Minecraft-style layout with clear slots, simple buttons and readable labels.
- Warm wood and brown tones with restrained gold/metal accents.
- Crisp pixel art consistent with vanilla Minecraft textures.
- Simple, readable screens for the barrel, recipes, trading, orders and tavern management.
- Consistent visual language across all menus.

### Visitor commands (operator)

- `/tavern visitors spawn <count>` — spawn 1 to 12 visitors nearby.
- `/tavern visitors clear` — remove mod-spawned visitors within 32 blocks.
- `O` — open the tavern menu.

Visitors now look for a nearby stair-block seat next to a solid block, move toward it, sit, periodically swing their mug hand as a drinking gesture, and leave after roughly two minutes. If no suitable seat is found, they keep searching. Movement is currently simplified and does not include full obstacle-aware pathfinding. The menu is still a visual shell; its tabs are not connected to recipes or orders yet.

### Building

Requires JDK 25 and Gradle 9.8 or newer:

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
