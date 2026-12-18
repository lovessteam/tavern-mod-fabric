package ru.tavernmod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class TavernVisitors {
    private static final Map<UUID, Visit> VISITS = new HashMap<>();
    private static final Map<SeatKey, UUID> SEAT_OWNERS = new HashMap<>();
    private static final Map<UUID, Integer> ARRIVAL_TICKS = new HashMap<>();
    private static final Item[] MENU = {ModItems.ALE, ModItems.CIDER, ModItems.MEAD, ModItems.STOUT,
        ModItems.LAGER, ModItems.PORTER, ModItems.RED_WINE, ModItems.BERRY_WINE,
        ModItems.RUM, ModItems.WHISKEY, ModItems.VODKA, ModItems.CHERRY_LIQUEUR,
        ModItems.JAGERMEISTER, ModItems.RED_BULL, ModItems.TAVERN_STEW, ModItems.MEAT_PIE,
        ModItems.BERRY_TART, ModItems.HONEY_BREAD};
    private static final int DRINK_ORDER_PRICE = 3;
    private static final int FOOD_ORDER_PRICE = 5;

    private TavernVisitors() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("tavern")
                .then(Commands.literal("visitors")
                    .then(Commands.literal("status")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            UUID ownerId = player.getUUID();
                            long active = VISITS.values().stream()
                                .filter(visit -> visit.owner.equals(ownerId)).count();
                            long seated = VISITS.values().stream()
                                .filter(visit -> visit.owner.equals(ownerId) && visit.seated).count();
                            long waiting = VISITS.values().stream()
                                .filter(visit -> visit.owner.equals(ownerId) && !visit.seated).count();
                            int maximum = maximumVisitors(TavernEconomy.reputation(ownerId), ownerId);
                            context.getSource().sendSuccess(() -> Component.literal(
                                "Посетители: " + active + "/" + maximum
                                    + " | за столиками: " + seated + " | ожидают места: " + waiting + "."),
                                false);
                            return 1;
                        }))
                    .then(Commands.literal("spawn")
                        .then(Commands.argument("количество", IntegerArgumentType.integer(1, 12))
                            .executes(context -> {
                                ServerPlayer player = context.getSource().getPlayerOrException();
                                int count = IntegerArgumentType.getInteger(context, "количество");
                                long active = VISITS.values().stream()
                                    .filter(visit -> visit.owner.equals(player.getUUID())).count();
                                int available = Math.max(0, maximumVisitors(
                                    TavernEconomy.reputation(player.getUUID()), player.getUUID()) - (int) active);
                                if (available == 0) {
                                    context.getSource().sendFailure(Component.literal(
                                        "В таверне уже максимальное количество посетителей для вашей репутации."));
                                    return 0;
                                }
                                int spawned = spawnAround(player, Math.min(count, available));
                                context.getSource().sendSuccess(
                                    () -> Component.literal("Посетителей создано: " + spawned + "."),
                                    false
                                );
                                return spawned;
                            })))
                    .then(Commands.literal("clear")
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            ServerLevel level = (ServerLevel) player.level();
                            AABB area = AABB.ofSize(player.position(), 64.0, 32.0, 64.0);
                            List<Villager> visitors = level.getEntitiesOfClass(
                                Villager.class, area,
                                villager -> {
                                    Visit visit = VISITS.get(villager.getUUID());
                                    return visit != null && visit.owner.equals(player.getUUID());
                                }
                            );
                            visitors.forEach(visitor -> {
                                releaseSeat(visitor.getUUID());
                                VISITS.remove(visitor.getUUID());
                                visitor.discard();
                            });
                            context.getSource().sendSuccess(
                                () -> Component.literal("Удалено посетителей: " + visitors.size() + "."),
                                false
                            );
                            return visitors.size();
                        })))
            )
        );

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide() || !(entity instanceof Villager visitor)) return net.minecraft.world.InteractionResult.PASS;
            Visit visit = VISITS.get(visitor.getUUID());
            if (visit == null || !visit.seated || visit.served) return net.minecraft.world.InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            if (!held.is(visit.order)) {
                player.sendSystemMessage(Component.literal("Посетитель ждёт: " + itemName(visit.order) + "."));
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
            int orderPrice = orderPrice(visit.order, visit.owner);
            if (isFoodOrder(visit.order)) orderPrice += TavernEconomy.foodOrderBonus(visit.owner);
            if (!TavernEconomy.give(visit.owner, orderPrice)) {
                player.sendSystemMessage(Component.literal("Не удалось принять оплату: баланс таверны переполнен."));
                return net.minecraft.world.InteractionResult.SUCCESS;
            }
            held.shrink(1);
            TavernEconomy.recordOrder(visit.owner, orderPrice, isFoodOrder(visit.order));
            visit.served = true;
            visit.servedAt = visit.age;
            visitor.swing(hand, SwingAnimation.DEFAULT);
            visitor.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(visit.order));
            int reputation = TavernEconomy.addReputation(visit.owner, 1);
            player.sendSystemMessage(Component.literal("Заказ подан! Получено " + orderPrice
                + " тавернные монеты. Репутация таверны: " + reputation + "/100."));
            ServerPlayer owner = ((ServerLevel) world).getServer().getPlayerList().getPlayer(visit.owner);
            if (owner != null && !owner.getUUID().equals(player.getUUID())) {
                owner.sendSystemMessage(Component.literal("Посетитель оплатил заказ: +" + orderPrice + " монеты."));
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                UUID ownerId = player.getUUID();
                int reputation = TavernEconomy.reputation(ownerId);
                int interval = TavernEconomy.arrivalInterval(ownerId, arrivalInterval(reputation));
                int maximumVisitors = maximumVisitors(reputation, ownerId);
                long activeVisitors = VISITS.values().stream()
                    .filter(visit -> visit.owner.equals(ownerId)).count();
                if (activeVisitors >= maximumVisitors) {
                    ARRIVAL_TICKS.put(ownerId, 0);
                    continue;
                }

                int elapsed = ARRIVAL_TICKS.getOrDefault(ownerId, 0) + 1;
                if (elapsed >= interval) {
                    ServerLevel playerLevel = (ServerLevel) player.level();
                    BlockPos availableSeat = findSeat(playerLevel, player.blockPosition(), 12, new UUID(0L, 0L));
                    if (availableSeat != null && spawnAround(player, 1) > 0) {
                        ARRIVAL_TICKS.put(ownerId, 0);
                        player.sendSystemMessage(Component.literal("К вашей таверне пришёл новый посетитель!"));
                    } else {
                        ARRIVAL_TICKS.put(ownerId, interval - 200);
                    }
                } else {
                    ARRIVAL_TICKS.put(ownerId, elapsed);
                }
            }

            for (ServerLevel level : server.getAllLevels()) {
                for (Map.Entry<UUID, Visit> entry : List.copyOf(VISITS.entrySet())) {
                    Entity entity = level.getEntity(entry.getKey());
                    if (entity instanceof Villager visitor && !visitor.isRemoved()) {
                        updateVisitor(visitor, entry.getValue(), level);
                    }
                }
            }
        });
    }

    public static int activeCount(UUID ownerId) {
        return (int) VISITS.values().stream().filter(visit -> visit.owner.equals(ownerId)).count();
    }

    public static int seatedCount(UUID ownerId) {
        return (int) VISITS.values().stream().filter(visit -> visit.owner.equals(ownerId) && visit.seated).count();
    }

    public static String pendingOrders(UUID ownerId) {
        List<Visit> queue = VISITS.values().stream()
            .filter(visit -> visit.owner.equals(ownerId) && visit.seated && !visit.served && visit.order != null)
            .sorted(java.util.Comparator.comparingInt(visit -> visit.seatTime))
            .limit(8)
            .toList();
        List<String> entries = new ArrayList<>();
        for (int i = 0; i < queue.size(); i++) {
            Visit visit = queue.get(i);
            int waitedMinutes = Math.max(0, (visit.age - visit.seatTime) / 1200);
            String urgency = waitedMinutes >= 5 ? " — ДОЛГО ЖДЁТ" : "";
            entries.add("#" + (i + 1) + " — " + itemName(visit.order).replace("|", "/").replace(";", ",")
                + " — " + waitedMinutes + " мин." + urgency);
        }
        return String.join("|", entries);
    }

    public static boolean cancelPendingOrder(ServerPlayer player, int orderIndex) {
        if (orderIndex < 0 || orderIndex >= 8) return false;
        List<Map.Entry<UUID, Visit>> queue = VISITS.entrySet().stream()
            .filter(entry -> entry.getValue().owner.equals(player.getUUID())
                && entry.getValue().seated && !entry.getValue().served && entry.getValue().order != null)
            .sorted(java.util.Comparator.comparingInt(entry -> entry.getValue().seatTime))
            .limit(8)
            .toList();
        if (orderIndex >= queue.size()) return false;
        Map.Entry<UUID, Visit> selected = queue.get(orderIndex);
        releaseSeat(selected.getKey());
        VISITS.remove(selected.getKey());
        for (ServerLevel level : ((ServerLevel) player.level()).getServer().getAllLevels()) {
            Entity entity = level.getEntity(selected.getKey());
            if (entity instanceof Villager visitor) {
                visitor.discard();
                break;
            }
        }
        player.sendSystemMessage(Component.literal("Заказ посетителя отменён."));
        return true;
    }

    public static int spawnFor(ServerPlayer player, int requested) {
        int available = Math.max(0, maximumVisitors(TavernEconomy.reputation(player.getUUID()), player.getUUID())
            - activeCount(player.getUUID()));
        return spawnAround(player, Math.min(Math.max(0, requested), available));
    }

    public static int clearFor(ServerPlayer player) {
        UUID ownerId = player.getUUID();
        List<UUID> ownedVisitors = VISITS.entrySet().stream()
            .filter(entry -> entry.getValue().owner.equals(ownerId))
            .map(Map.Entry::getKey)
            .toList();
        int removed = 0;
        for (UUID visitorId : ownedVisitors) {
            for (ServerLevel level : ((ServerLevel) player.level()).getServer().getAllLevels()) {
                Entity entity = level.getEntity(visitorId);
                if (entity instanceof Villager visitor) {
                    visitor.discard();
                    removed++;
                    break;
                }
            }
            releaseSeat(visitorId);
            VISITS.remove(visitorId);
        }
        return removed;
    }

    private static int arrivalInterval(int reputation) {
        if (reputation >= 80) return 2400;
        if (reputation >= 50) return 3600;
        if (reputation >= 25) return 4800;
        if (reputation >= 10) return 7200;
        return 9600;
    }

    private static int maximumVisitors(int reputation, UUID ownerId) {
        int base = reputation >= 80 ? 8 : reputation >= 50 ? 5 : reputation >= 25 ? 3 : reputation >= 10 ? 2 : 1;
        return base + TavernEconomy.visitorCapacityBonus(ownerId);
    }

    private static int spawnAround(ServerPlayer player, int requested) {
        if (requested <= 0) return 0;
        ServerLevel level = (ServerLevel) player.level();
        BlockPos origin = player.blockPosition();
        int spawned = 0;
        Set<BlockPos> tried = new HashSet<>();

        // Spread candidates around the tavern instead of repeatedly trying one blocked tile.
        for (int attempt = 0; attempt < 48 && spawned < requested; attempt++) {
            double angle = attempt * 2.399963229728653;
            int radius = 2 + (attempt % 4);
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * radius);

            BlockPos feet = null;
            for (int verticalOffset = 2; verticalOffset >= -2; verticalOffset--) {
                BlockPos candidate = new BlockPos(x, origin.getY() + verticalOffset, z);
                if (!tried.add(candidate)) continue;
                if (!level.getBlockState(candidate.below()).isSolid()
                    || !level.getBlockState(candidate).isAir()
                    || !level.getBlockState(candidate.above()).isAir()
                    || !level.getFluidState(candidate).isEmpty()
                    || !level.getFluidState(candidate.above()).isEmpty()) {
                    continue;
                }
                feet = candidate;
                break;
            }
            if (feet == null) continue;

            var villagerType = BuiltInRegistries.ENTITY_TYPE.getValue(
                Identifier.withDefaultNamespace("villager")
            );
            Entity created = villagerType.create(level, EntitySpawnReason.COMMAND);
            if (!(created instanceof Villager visitor)) continue;

            visitor.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
            if (!level.noCollision(visitor, visitor.getBoundingBox())) {
                visitor.discard();
                continue;
            }
            visitor.setNoAi(true);
            visitor.setPersistenceRequired();
            visitor.setCustomName(Component.literal("Посетитель"));
            visitor.setCustomNameVisible(false);
            visitor.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.WOODEN_MUG));
            visitor.setPose(Pose.STANDING);

            if (level.addFreshEntity(visitor)) {
                VISITS.put(visitor.getUUID(), new Visit(player.getUUID()));
                spawned++;
            } else {
                visitor.discard();
            }
        }

        return spawned;
    }

    private static final String[] LOOK_DIALOGUE = {
        "Добрый вечер! У вас здесь уютно.",
        "Хорошее место, чтобы отдохнуть.",
        "Что сегодня посоветуете попробовать?",
        "Кажется, сегодня будет отличный вечер.",
        "Не забудьте про мой заказ!",
        "У вас всегда так оживлённо?",
        "Приятная таверна. Загляну ещё."
    };
    private static final String[] WAIT_DIALOGUE = {
        "Извините, мой заказ скоро будет готов?",
        "Я уже немного проголодался.",
        "Не хотелось бы ждать слишком долго.",
        "Можно узнать, как продвигается мой заказ?"
    };
    private static final String[] BLOCKED_DIALOGUE = {
        "Извините, можно пройти?",
        "Вы немного загораживаете дорогу.",
        "Осторожнее, пожалуйста, я тут прохожу.",
        "Позвольте протиснуться.",
        "Не могли бы вы чуть отойти?"
    };

    private static void sayTo(ServerPlayer player, Visit visit, Villager visitor, String[] lines) {
        if (visit.age < visit.nextSpeechAt) return;
        player.sendSystemMessage(Component.literal("<Посетитель> "
            + lines[visitor.getRandom().nextInt(lines.length)]));
        visit.nextSpeechAt = visit.age + 160 + visitor.getRandom().nextInt(120);
    }

    private static void checkLookDialogue(Villager visitor, Visit visit, ServerLevel level) {
        if (visit.age < visit.nextSpeechAt) return;
        for (ServerPlayer player : level.players()) {
            if (visitor.distanceToSqr(player) > 36.0 || !player.hasLineOfSight(visitor)) continue;
            net.minecraft.world.phys.Vec3 toVisitor = visitor.getEyePosition()
                .subtract(player.getEyePosition()).normalize();
            if (player.getLookAngle().dot(toVisitor) >= 0.985) {
                sayTo(player, visit, visitor, LOOK_DIALOGUE);
                return;
            }
        }
    }

    private static void checkBlockingDialogue(Villager visitor, Visit visit, ServerLevel level, AABB nextBox) {
        if (visit.age < visit.nextSpeechAt) return;
        AABB blockedArea = nextBox.inflate(0.18, 0.05, 0.18);
        for (ServerPlayer player : level.players()) {
            if (blockedArea.intersects(player.getBoundingBox())) {
                sayTo(player, visit, visitor, BLOCKED_DIALOGUE);
                return;
            }
        }
    }

    private static void updateVisitor(Villager visitor, Visit visit, ServerLevel level) {
        visit.age++;
        checkLookDialogue(visitor, visit, level);
        if (visit.age > 7200) {
            releaseSeat(visitor.getUUID());
            VISITS.remove(visitor.getUUID());
            visitor.discard();
            return;
        }

        if (visit.leaving) {
            if (visit.path == null || visit.pathIndex >= visit.path.size()) {
                VISITS.remove(visitor.getUUID());
                visitor.discard();
                return;
            }
            BlockPos waypoint = visit.path.get(visit.pathIndex);
            double targetX = waypoint.getX() + 0.5;
            double targetZ = waypoint.getZ() + 0.5;
            double dx = targetX - visitor.getX();
            double dz = targetZ - visitor.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance <= 0.12) {
                visit.pathIndex++;
                if (visit.pathIndex >= visit.path.size()) {
                    VISITS.remove(visitor.getUUID());
                    visitor.discard();
                    return;
                }
            } else {
                double step = Math.min(0.055, distance);
                double moveX = dx / distance * step;
                double moveZ = dz / distance * step;
                AABB nextBox = visitor.getBoundingBox().move(moveX, 0.0, moveZ);
                if (level.noCollision(visitor, nextBox)) {
                    visitor.setPos(visitor.getX() + moveX, visitor.getY(), visitor.getZ() + moveZ);
                    visitor.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
                    visitor.setPose(Pose.STANDING);
                } else {
                    checkBlockingDialogue(visitor, visit, level, nextBox);
                    // Recalculate the route if another entity or block obstructs the exit.
                    visit.path = findPathAway(level, visitor, visitor.blockPosition());
                    visit.pathIndex = 0;
                    if (visit.path == null || visit.path.isEmpty()) {
                        VISITS.remove(visitor.getUUID());
                        visitor.discard();
                    }
                }
            }
            return;
        }

        if (visit.seat == null && visit.age % 40 == 0) {
            visit.seat = findSeat(level, visitor.blockPosition(), 12, visitor.getUUID());
            if (visit.seat != null) {
                visit.path = findPathToSeat(level, visitor, visitor.blockPosition(), visit.seat);
                if (visit.path == null) {
                    visit.seat = null;
                } else {
                    visit.pathIndex = 0;
                    SEAT_OWNERS.put(seatKey(level, visit.seat), visitor.getUUID());
                }
            }
        }

        // If no suitable chair is nearby, keep guests moving around the tavern
        // instead of leaving them frozen at their spawn point.
        if (visit.seat == null && !visit.seated && visit.age % 50 == 0) {
            BlockPos center = visitor.blockPosition();
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
            if (owner != null && owner.level() == level
                    && visitor.distanceToSqr(owner) > 100.0) {
                center = owner.blockPosition();
            }
            for (int attempt = 0; attempt < 12; attempt++) {
                int dx = visitor.getRandom().nextInt(9) - 4;
                int dz = visitor.getRandom().nextInt(9) - 4;
                if (dx == 0 && dz == 0) continue;
                BlockPos candidate = center.offset(dx, 0, dz);
                if (!isWalkable(level, visitor, candidate)) continue;
                visit.wanderTarget = candidate.immutable();
                break;
            }
        }

        if (visit.seat == null && !visit.seated && visit.wanderTarget != null) {
            double targetX = visit.wanderTarget.getX() + 0.5;
            double targetZ = visit.wanderTarget.getZ() + 0.5;
            double dx = targetX - visitor.getX();
            double dz = targetZ - visitor.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance <= 0.16) {
                visit.wanderTarget = null;
            } else {
                double step = Math.min(0.035, distance);
                double moveX = dx / distance * step;
                double moveZ = dz / distance * step;
                AABB nextBox = visitor.getBoundingBox().move(moveX, 0.0, moveZ);
                if (level.noCollision(visitor, nextBox)) {
                    visitor.setPos(visitor.getX() + moveX, visitor.getY(), visitor.getZ() + moveZ);
                    visitor.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
                    visitor.setPose(Pose.STANDING);
                } else {
                    visit.wanderTarget = null;
                }
            }
        }

        if (visit.seat != null && (!(level.getBlockState(visit.seat).getBlock() instanceof StairBlock || level.getBlockState(visit.seat).is(TavernBlocks.TAVERN_CHAIR))
            || !level.getBlockState(visit.seat.above()).isAir())) {
            releaseSeat(visitor.getUUID());
            visit.seat = null;
            visit.seated = false;
            visit.path = null;
            visitor.setPose(Pose.STANDING);
        }

        if (visit.seat != null && !visit.seated) {
            if (visit.path == null) {
                releaseSeat(visitor.getUUID());
                visit.seat = null;
            } else if (visit.pathIndex < visit.path.size()) {
                BlockPos waypoint = visit.path.get(visit.pathIndex);
                double targetX = waypoint.getX() + 0.5;
                double targetZ = waypoint.getZ() + 0.5;
                double dx = targetX - visitor.getX();
                double dz = targetZ - visitor.getZ();
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance <= 0.12) {
                    visit.pathIndex++;
                } else {
                    double step = Math.min(0.055, distance);
                    double moveX = dx / distance * step;
                    double moveZ = dz / distance * step;
                    var nextBox = visitor.getBoundingBox().move(moveX, 0.0, moveZ);
                    if (level.noCollision(visitor, nextBox)) {
                        visitor.setPos(visitor.getX() + moveX, visitor.getY(), visitor.getZ() + moveZ);
                        visitor.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
                        visitor.setPose(Pose.STANDING);
                    } else {
                        checkBlockingDialogue(visitor, visit, level, nextBox);
                        releaseSeat(visitor.getUUID());
                        visit.seat = null;
                        visit.path = null;
                        visitor.setPose(Pose.STANDING);
                    }
                }
            } else {
                double targetX = visit.seat.getX() + 0.5;
                double targetZ = visit.seat.getZ() + 0.5;
                double dx = targetX - visitor.getX();
                double dz = targetZ - visitor.getZ();
                visitor.setPos(targetX, visit.seat.getY(), targetZ);
                visitor.setPose(Pose.SITTING);
                net.minecraft.core.Direction tableDirection = seatTableDirection(level, visit.seat);
                if (tableDirection != null) {
                    visitor.setYRot((float) Math.toDegrees(Math.atan2(
                        -tableDirection.getStepX(), tableDirection.getStepZ())));
                } else {
                    visitor.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
                }
                visit.seated = true;
                visit.seatTime = visit.age;
                if (visit.order == null) {
                    visit.order = MENU[visitor.getRandom().nextInt(MENU.length)];
                    visit.orderCount = 1;
                }
                boolean foodOrder = isFoodOrder(visit.order);
                visitor.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(foodOrder ? net.minecraft.world.item.Items.BOWL : ModItems.WOODEN_MUG));
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
                if (owner != null) {
                    int quotedPrice = orderPrice(visit.order, visit.owner)
                        + (isFoodOrder(visit.order) ? TavernEconomy.foodOrderBonus(visit.owner) : 0);
                    owner.sendSystemMessage(Component.literal("Новый заказ: " + itemName(visit.order)
                        + ". Поднеси заказ посетителю (" + quotedPrice + " монет)."));
                }
            }
        }

        if (visit.seated) {
            visitor.setPose(Pose.SITTING);

            // Seated guests glance toward nearby players instead of staring straight ahead.
            ServerPlayer nearbyPlayer = null;
            double nearestDistance = 64.0;
            for (ServerPlayer candidate : level.players()) {
                double distanceToPlayer = visitor.distanceToSqr(candidate);
                if (distanceToPlayer < nearestDistance) {
                    nearestDistance = distanceToPlayer;
                    nearbyPlayer = candidate;
                }
            }
            net.minecraft.core.Direction tableDirection = seatTableDirection(level, visit.seat);
            if (tableDirection != null) {
                float tableYaw = (float) Math.toDegrees(Math.atan2(
                    -tableDirection.getStepX(), tableDirection.getStepZ()));
                visitor.setYRot(tableYaw);
            }
            if (nearbyPlayer != null) {
                double dx = nearbyPlayer.getX() - visitor.getX();
                double dz = nearbyPlayer.getZ() - visitor.getZ();
                float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
                float relativeYaw = visitor.getYRot()
                    + net.minecraft.util.Mth.clamp(
                        net.minecraft.util.Mth.wrapDegrees(targetYaw - visitor.getYRot()), -55.0F, 55.0F);
                if (visit.age % 10 == 0) {
                    float currentHeadYaw = visitor.getYHeadRot();
                    float difference = net.minecraft.util.Mth.wrapDegrees(relativeYaw - currentHeadYaw);
                    visitor.setYHeadRot(currentHeadYaw
                        + net.minecraft.util.Mth.clamp(difference, -6.0F, 6.0F));
                }
                visit.nextIdleLookAt = visit.age + 60 + visitor.getRandom().nextInt(100);
            } else {
                // Keep the body facing the table while the head occasionally looks around.
                if (visit.age >= visit.nextIdleLookAt) {
                    visit.idleLookYaw = visitor.getYRot()
                        + visitor.getRandom().nextInt(111) - 55;
                    visit.nextIdleLookAt = visit.age + 50 + visitor.getRandom().nextInt(90);
                }
                float currentHeadYaw = visitor.getYHeadRot();
                float yawDifference = net.minecraft.util.Mth.wrapDegrees(visit.idleLookYaw - currentHeadYaw);
                visitor.setYHeadRot(currentHeadYaw
                    + net.minecraft.util.Mth.clamp(yawDifference, -3.0F, 3.0F));
            }

            // A guest can pick up their exact drink order from a stocked wine rack.
            if (!visit.served && !isFoodOrder(visit.order) && visit.age % 20 == 0) {
                int drinkPrice = orderPrice(visit.order, visit.owner);
                if (TavernEconomy.balance(visit.owner) <= Integer.MAX_VALUE - drinkPrice
                        && TavernBlocks.takeDrinkFromRack(level, visitor.blockPosition(), visit.order)
                        && TavernEconomy.give(visit.owner, drinkPrice)) {
                    TavernEconomy.recordOrder(visit.owner, drinkPrice, false);
                    visit.served = true;
                    visit.servedAt = visit.age;
                    visitor.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(visit.order));
                    visitor.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
                    int reputation = TavernEconomy.addReputation(visit.owner, 1);
                    ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
                    if (owner != null) {
                        owner.sendSystemMessage(Component.literal("Посетитель сам взял напиток со стеллажа: "
                            + itemName(visit.order) + ". Получено " + drinkPrice
                            + " монет. Репутация: " + reputation + "/100."));
                    }
                }
            }

            // Food orders can be self-served from nearby tavern storage containers.
            if (!visit.served && isFoodOrder(visit.order) && visit.age % 20 == 0) {
                tryServeFoodFromNearbyStorage(level, visitor, visit);
            }

            // Guests occasionally ask about an order that has been waiting for a while.
            if (!visit.served && visit.age - visit.seatTime >= visit.nextWaitDialogueAt) {
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
                if (owner != null && visit.age >= visit.nextSpeechAt) {
                    sayTo(owner, visit, visitor, WAIT_DIALOGUE);
                }
                visit.nextWaitDialogueAt += 1200;
            }

            // Remind the tavern owner about an unserved order at reasonable intervals.
            if (!visit.served && visit.age - visit.seatTime >= visit.nextReminderAt) {
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
                if (owner != null) {
                    owner.sendSystemMessage(Component.literal("Посетитель всё ещё ждёт заказ: "
                        + itemName(visit.order) + "."));
                }
                visit.nextReminderAt += 400;
            }

            if (visit.served && visit.age - visit.servedAt > 1200) {
                // Happy guests may stay for another round instead of leaving immediately.
                if (visit.orderCount < 3 && visitor.getRandom().nextInt(100) < 65) {
                    Item previousOrder = visit.order;
                    Item nextOrder = MENU[visitor.getRandom().nextInt(MENU.length)];
                    if (nextOrder == previousOrder) {
                        nextOrder = MENU[(java.util.Arrays.asList(MENU).indexOf(nextOrder) + 1) % MENU.length];
                    }
                    visit.order = nextOrder;
                    visit.orderCount++;
                    visit.served = false;
                    visit.servedAt = 0;
                    visit.seatTime = visit.age;
                    visit.nextReminderAt = 400;
                    visit.nextWaitDialogueAt = 1200;
                    boolean foodOrder = isFoodOrder(nextOrder);
                    visitor.setItemSlot(EquipmentSlot.MAINHAND,
                        new ItemStack(foodOrder ? net.minecraft.world.item.Items.BOWL : ModItems.WOODEN_MUG));
                    ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
                    if (owner != null) {
                        int quotedPrice = orderPrice(nextOrder, visit.owner)
                            + (foodOrder ? TavernEconomy.foodOrderBonus(visit.owner) : 0);
                        owner.sendSystemMessage(Component.literal("Посетитель хочет ещё: "
                            + itemName(nextOrder) + ". Заказ №" + visit.orderCount
                            + " — поднеси его к столику (" + quotedPrice + " монет)."));
                    }
                } else {
                    // Guests who ordered more than once may leave a small tip.
                    if (visit.orderCount > 1 && visitor.getRandom().nextInt(100) < 45) {
                        int tip = 1 + visitor.getRandom().nextInt(Math.min(3, visit.orderCount));
                        if (TavernEconomy.give(visit.owner, tip)) {
                            TavernEconomy.recordTip(visit.owner, tip);
                            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
                            if (owner != null) {
                                owner.sendSystemMessage(Component.literal("Довольный посетитель оставил чаевые: +"
                                    + tip + " монеты."));
                            }
                        }
                    }
                    visit.path = findPathAway(level, visitor, visitor.blockPosition());
                    visit.pathIndex = 0;
                    visit.leaving = true;
                    visit.seated = false;
                    releaseSeat(visitor.getUUID());
                    visitor.setPose(Pose.STANDING);
                    if (visit.path == null || visit.path.isEmpty()) {
                        VISITS.remove(visitor.getUUID());
                        visitor.discard();
                    }
                    return;
                }
            }
            if (visit.served) {
                int elapsedSinceServing = visit.age - visit.servedAt;
                boolean foodOrder = isFoodOrder(visit.order);
                int actionInterval = foodOrder ? 48 : 64;
                if (elapsedSinceServing > 0 && elapsedSinceServing % actionInterval == 0) {
                    visitor.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
                    SoundEvent actionSound = foodOrder ? TavernSounds.VISITOR_EAT : TavernSounds.VISITOR_SIP;
                    level.playSound(null, visitor.blockPosition(), actionSound,
                        SoundSource.NEUTRAL, 0.55F, 0.92F + visitor.getRandom().nextFloat() * 0.16F);
                }
            }
            if (!visit.served && visit.age - visit.seatTime > 2400) {
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
                int reputation = TavernEconomy.loseReputation(visit.owner, 1);
                if (owner != null) {
                    owner.sendSystemMessage(Component.literal("Посетитель ушёл, не дождавшись заказа. Репутация таверны: "
                        + reputation + "/100."));
                }
                releaseSeat(visitor.getUUID());
                VISITS.remove(visitor.getUUID());
                visitor.discard();
            }
        }
    }

    private static boolean tryServeFoodFromNearbyStorage(ServerLevel level, Villager visitor, Visit visit) {
        int price = orderPrice(visit.order, visit.owner) + TavernEconomy.foodOrderBonus(visit.owner);
        if (TavernEconomy.balance(visit.owner) > Integer.MAX_VALUE - price) return false;

        BlockPos center = visitor.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-5, -2, -5), center.offset(5, 2, 5))) {
            if (!(level.getBlockEntity(pos) instanceof Container container)) continue;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                if (!container.getItem(slot).is(visit.order)) continue;
                ItemStack food = container.removeItem(slot, 1);
                if (food.isEmpty()) continue;
                container.setChanged();
                if (!TavernEconomy.give(visit.owner, price)) {
                    ItemStack remaining = container.getItem(slot);
                    if (remaining.isEmpty()) {
                        container.setItem(slot, food);
                    } else if (ItemStack.isSameItemSameComponents(remaining, food)
                            && remaining.getCount() < remaining.getMaxStackSize()) {
                        remaining.grow(food.getCount());
                    } else {
                        level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level,
                            pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, food));
                    }
                    container.setChanged();
                    return false;
                }
                TavernEconomy.recordOrder(visit.owner, price, true);
                visit.served = true;
                visit.servedAt = visit.age;
                visitor.setItemSlot(EquipmentSlot.MAINHAND, food);
                visitor.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
                int reputation = TavernEconomy.addReputation(visit.owner, 1);
                ServerPlayer owner = level.getServer().getPlayerList().getPlayer(visit.owner);
                if (owner != null) {
                    owner.sendSystemMessage(Component.literal("Посетитель сам взял еду из ближайшего сундука: "
                        + itemName(visit.order) + ". Получено " + price
                        + " монет. Репутация: " + reputation + "/100."));
                }
                return true;
            }
        }
        return false;
    }

    private static net.minecraft.core.Direction seatTableDirection(ServerLevel level, BlockPos seat) {
        net.minecraft.core.Direction fallback = null;
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos beside = seat.relative(direction);
            if (level.getBlockState(beside).is(TavernBlocks.TAVERN_TABLE)) return direction;
            if (fallback == null && level.getBlockState(beside.above()).isSolid()) fallback = direction;
        }
        return fallback;
    }

    private static BlockPos findSeat(ServerLevel level, BlockPos center, int radius, UUID visitorId) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.betweenClosed(
            center.offset(-radius, -2, -radius), center.offset(radius, 2, radius))) {
            if (!(level.getBlockState(pos).getBlock() instanceof StairBlock || level.getBlockState(pos).is(TavernBlocks.TAVERN_CHAIR))
                || !level.getBlockState(pos.above()).isAir()) {
                continue;
            }

            boolean hasTable = false;
            for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos beside = pos.relative(direction).above();
                if (level.getBlockState(beside).isSolid() || level.getBlockState(beside.below()).is(TavernBlocks.TAVERN_TABLE)) {
                    hasTable = true;
                    break;
                }
            }
            if (!hasTable) continue;

            UUID owner = SEAT_OWNERS.get(seatKey(level, pos));
            if (owner != null && !owner.equals(visitorId)) continue;

            double distance = pos.distSqr(center);
            if (distance < bestDistance) {
                best = pos.immutable();
                bestDistance = distance;
            }
        }
        return best;
    }

    /**
     * Breadth-first search on the tavern floor. Visitors follow the returned
     * sequence of clear floor tiles and only approach a seat from an adjacent tile.
     */
    private static List<BlockPos> findPathToSeat(ServerLevel level, Villager visitor, BlockPos start, BlockPos seat) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Map<BlockPos, BlockPos> previous = new HashMap<>();
        Set<BlockPos> visited = new HashSet<>();
        BlockPos origin = start.immutable();
        queue.add(origin);
        visited.add(origin);
        BlockPos destination = null;
        net.minecraft.core.Direction[] directions = {
            net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
            net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.EAST
        };

        while (!queue.isEmpty() && visited.size() <= 512) {
            BlockPos current = queue.removeFirst();
            if (current.distManhattan(seat) == 1) {
                destination = current;
                break;
            }
            for (net.minecraft.core.Direction direction : directions) {
                BlockPos next = current.relative(direction).immutable();
                if (visited.contains(next) || !isWalkable(level, visitor, next)) continue;
                visited.add(next);
                previous.put(next, current);
                queue.addLast(next);
            }
        }

        if (destination == null) return null;
        List<BlockPos> reversed = new ArrayList<>();
        BlockPos cursor = destination;
        while (!cursor.equals(origin)) {
            reversed.add(cursor);
            cursor = previous.get(cursor);
            if (cursor == null) return null;
        }
        java.util.Collections.reverse(reversed);
        return reversed;
    }

    /**
     * Finds a clear same-floor route away from the tavern seating area.
     * The visitor walks at least six blocks from its seat before despawning.
     */
    private static List<BlockPos> findPathAway(ServerLevel level, Villager visitor, BlockPos start) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Map<BlockPos, BlockPos> previous = new HashMap<>();
        Set<BlockPos> visited = new HashSet<>();
        BlockPos origin = start.immutable();
        queue.add(origin);
        visited.add(origin);
        BlockPos destination = null;
        net.minecraft.core.Direction[] directions = {
            net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
            net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.EAST
        };

        while (!queue.isEmpty() && visited.size() <= 512) {
            BlockPos current = queue.removeFirst();
            if (!current.equals(origin) && current.distManhattan(origin) >= 6) {
                destination = current;
                break;
            }
            for (net.minecraft.core.Direction direction : directions) {
                BlockPos next = current.relative(direction).immutable();
                if (visited.contains(next) || !isWalkable(level, visitor, next)) continue;
                visited.add(next);
                previous.put(next, current);
                queue.addLast(next);
            }
        }

        if (destination == null) return null;
        List<BlockPos> reversed = new ArrayList<>();
        BlockPos cursor = destination;
        while (!cursor.equals(origin)) {
            reversed.add(cursor);
            cursor = previous.get(cursor);
            if (cursor == null) return null;
        }
        java.util.Collections.reverse(reversed);
        return reversed;
    }

    private static boolean isWalkable(ServerLevel level, Villager visitor, BlockPos feet) {
        if (!level.getBlockState(feet).isAir()
            || !level.getBlockState(feet.above()).isAir()
            || !level.getBlockState(feet.below()).isSolid()) {
            return false;
        }
        double dx = feet.getX() + 0.5 - visitor.getX();
        double dz = feet.getZ() + 0.5 - visitor.getZ();
        return level.noCollision(visitor, visitor.getBoundingBox().move(dx, 0.0, dz));
    }

    private static boolean isFoodOrder(Item item) {
        return item == ModItems.TAVERN_STEW || item == ModItems.MEAT_PIE
            || item == ModItems.BERRY_TART || item == ModItems.HONEY_BREAD;
    }

    private static int orderPrice(Item item, UUID owner) {
        boolean food = item == ModItems.TAVERN_STEW || item == ModItems.MEAT_PIE
            || item == ModItems.BERRY_TART || item == ModItems.HONEY_BREAD;
        return food ? TavernEconomy.foodPrice(owner) : TavernEconomy.drinkPrice(owner);
    }

    private static String itemName(Item item) {
        return item.getName(new ItemStack(item)).getString();
    }

    private static SeatKey seatKey(ServerLevel level, BlockPos pos) {
        return new SeatKey(level.dimension().toString(), pos.immutable());
    }

    private static void releaseSeat(UUID visitorId) {
        SEAT_OWNERS.entrySet().removeIf(entry -> entry.getValue().equals(visitorId));
    }

    private record SeatKey(String dimension, BlockPos pos) {}

    private static final class Visit {
        private final UUID owner;
        private Item order;
        private int orderCount;
        private boolean served;
        private int servedAt;
        private int age;
        private BlockPos seat;
        private List<BlockPos> path;
        private int pathIndex;
        private boolean seated;
        private boolean leaving;
        private int seatTime;
        private int nextReminderAt = 400;
        private int nextWaitDialogueAt = 1200;
        private int nextIdleLookAt = 40;
        private int nextSpeechAt = 100;
        private float idleLookYaw;
        private BlockPos wanderTarget;

        private Visit(UUID owner) {
            this.owner = owner;
        }
    }
}
