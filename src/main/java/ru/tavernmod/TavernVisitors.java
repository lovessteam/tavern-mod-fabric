package ru.tavernmod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;

public final class TavernVisitors {
    private static final String VISITOR_TAG = "tavern_visitor";

    private TavernVisitors() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(Commands.literal("tavern")
                .then(Commands.literal("visitors")
                    .then(Commands.literal("spawn")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("количество", IntegerArgumentType.integer(1, 12))
                            .executes(context -> {
                                ServerPlayer player = context.getSource().getPlayerOrException();
                                int count = IntegerArgumentType.getInteger(context, "количество");
                                int spawned = spawnAround(player, count);
                                context.getSource().sendSuccess(
                                    () -> Component.literal("Посетителей создано: " + spawned + "."),
                                    false
                                );
                                return spawned;
                            })))
                    .then(Commands.literal("clear")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            ServerPlayer player = context.getSource().getPlayerOrException();
                            ServerLevel level = player.serverLevel();
                            AABB area = AABB.ofSize(player.position(), 64.0, 32.0, 64.0);
                            List<Villager> visitors = level.getEntitiesOfClass(
                                Villager.class, area,
                                villager -> villager.getTags().contains(VISITOR_TAG)
                            );
                            visitors.forEach(Villager::discard);
                            context.getSource().sendSuccess(
                                () -> Component.literal("Удалено посетителей: " + visitors.size() + "."),
                                false
                            );
                            return visitors.size();
                        })))
            )
        );
    }

    private static int spawnAround(ServerPlayer player, int requested) {
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        int spawned = 0;

        for (int i = 0; i < requested; i++) {
            double angle = (Math.PI * 2.0 * i) / requested;
            int radius = 2 + (i % 3);
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * radius);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * radius);
            BlockPos feet = new BlockPos(x, origin.getY(), z);

            if (!level.getBlockState(feet.below()).isSolid()
                || !level.getBlockState(feet).isAir()
                || !level.getBlockState(feet.above()).isAir()) {
                continue;
            }

            Villager visitor = net.minecraft.world.entity.EntityType.VILLAGER
                .create(level, EntitySpawnReason.COMMAND);
            if (visitor == null) continue;

            visitor.setPos(x + 0.5, feet.getY(), z + 0.5);
            visitor.setNoAi(true);
            visitor.setInvulnerable(true);
            visitor.setPersistenceRequired();
            visitor.addTag(VISITOR_TAG);
            visitor.setCustomName(Component.literal("Посетитель"));
            visitor.setCustomNameVisible(false);
            visitor.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.WOODEN_MUG));
            visitor.setPose(Pose.SITTING);

            if (level.addFreshEntity(visitor)) spawned++;
        }

        return spawned;
    }
}
