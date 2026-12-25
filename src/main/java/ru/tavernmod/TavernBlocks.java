package ru.tavernmod;

import java.util.HashMap;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.Iterator;
import java.util.Map;
import java.util.List;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TavernBlocks {
    private static final int FERMENTATION_TICKS = 20 * 60 * 2;
    private static final Map<BarrelKey, FermentationBatch> BATCHES = new HashMap<>();
    private static final ArrayDeque<HerbChunkKey> HERB_CHUNKS = new ArrayDeque<>();
    private static final Set<HerbChunkKey> QUEUED_HERB_CHUNKS = new HashSet<>();
    private static final Map<RackKey, Item> RACK_ITEMS = new HashMap<>();
    private static final Map<BarrelKey, Long> HOOKAH_COOLDOWNS = new HashMap<>();
    private static final Map<BarrelKey, PouringBatch> ACTIVE_POURS = new HashMap<>();
    private static Path fermentationFile;
    private static int saveTickCounter;

    public static final Block FERMENTING_BARREL = registerBarrel();
    public static final Block GRAPE_BUSH = registerGrapeBush();
    public static final Block HERB_PLANT = registerHerbPlant();

    public static final Block TAVERN_TABLE = registerFurniture("tavern_table");
    public static final Block TAVERN_CHAIR = registerFurniture("tavern_chair");
    public static final Block BAR_COUNTER = registerFurniture("bar_counter");
    public static final Block BOTTLE_SHELF = registerFurniture("bottle_shelf");
    public static final Block WINE_RACK = registerFurniture("wine_rack");
    public static final Block HOOKAH = registerFurniture("hookah");

    private static Block registerFurniture(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, name);
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        Block block = new TavernFurnitureBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion().setId(key), name);
        Registry.register(BuiltInRegistries.BLOCK, id, block);
        Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
        return block;
    }

    private TavernBlocks() {}

    private static Block registerGrapeBush() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "grape_bush");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new GrapeBushBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH).setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, id, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item item = new BlockItem(block, new Item.Properties().setId(itemKey));
        Registry.register(BuiltInRegistries.ITEM, id, item);
        return block;
    }

    private static Block registerHerbPlant() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "herb_plant");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new HerbPlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH).setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, id, block);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, new Item.Properties().setId(itemKey)));
        return block;
    }

    private static Block registerBarrel() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "fermenting_barrel");
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = new FermentingBarrelBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL).noOcclusion().setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, id, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Item item = new BlockItem(block, new Item.Properties().setId(itemKey));
        Registry.register(BuiltInRegistries.ITEM, id, item);
        return block;
    }

    public static void initialize() {
        ServerTickEvents.END_SERVER_TICK.register(TavernBlocks::tickFermentation);
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk, generated) -> {
            if (!generated || world.dimension() != net.minecraft.world.level.Level.OVERWORLD
                    || HERB_CHUNKS.size() >= 256 || world.getRandom().nextInt(8) != 0) return;
            HerbChunkKey key = new HerbChunkKey((ServerLevel) world,
                chunk.getPos().x(), chunk.getPos().z());
            if (QUEUED_HERB_CHUNKS.add(key)) HERB_CHUNKS.addLast(key);
        });

        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            var heldStack = player.getItemInHand(hand);
            if (heldStack.is(ModItems.GRAPES)
                    && hit.getDirection() == net.minecraft.core.Direction.UP) {
                BlockPos plantingPos = hit.getBlockPos().above();
                if (level.getBlockState(plantingPos).canBeReplaced()
                        && GRAPE_BUSH.defaultBlockState().canSurvive(level, plantingPos)) {
                    if (!level.isClientSide()) {
                        level.setBlock(plantingPos, GRAPE_BUSH.defaultBlockState(), 3);
                        if (!player.getAbilities().instabuild) {
                            heldStack.shrink(1);
                        }
                    }
                    return InteractionResult.SUCCESS;
                }
            }

            BlockState clickedState = level.getBlockState(hit.getBlockPos());
            if (clickedState.is(TAVERN_TABLE)) {
                if (level.isClientSide()) return InteractionResult.SUCCESS;
                boolean hasPowder = clickedState.getValue(TavernFurnitureBlock.POWDER);
                if (heldStack.is(ModItems.MAGIC_SALT)) {
                    if (hasPowder) {
                        player.sendSystemMessage(Component.translatable("message.tavern.salt.already"));
                    } else {
                        level.setBlock(hit.getBlockPos(), clickedState.setValue(TavernFurnitureBlock.POWDER, true), 3);
                        if (!player.getAbilities().instabuild) heldStack.shrink(1);
                        level.playSound(null, hit.getBlockPos(), net.minecraft.sounds.SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.7F, 1.15F);
                        player.sendSystemMessage(Component.translatable("message.tavern.salt.placed"));
                    }
                    return InteractionResult.SUCCESS;
                }
                if (hasPowder && heldStack.isEmpty()) {
                    level.setBlock(hit.getBlockPos(), clickedState.setValue(TavernFurnitureBlock.POWDER, false), 3);
                    ServerLevel tableLevel = (ServerLevel) level;
                    double px = hit.getBlockPos().getX() + 0.5;
                    double py = hit.getBlockPos().getY() + 1.02;
                    double pz = hit.getBlockPos().getZ() + 0.5;
                    tableLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, px, py, pz, 18, 0.18, 0.04, 0.18, 0.015);
                    tableLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, px, py, pz, 5, 0.12, 0.05, 0.12, 0.01);
                    level.playSound(null, hit.getBlockPos(), net.minecraft.sounds.SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.8F, 1.3F);
                    player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 30 * 20, 1));
                    player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.HASTE, 30 * 20, 0));
                    player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, 12 * 20, 0));
                    player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, 20 * 20, 0));
                    ModItems.grantAdvancement(tableLevel, player, "magic_powder");
                    player.sendSystemMessage(Component.translatable("message.tavern.salt.used"));
                    return InteractionResult.SUCCESS;
                }
                if (hasPowder) {
                    player.sendSystemMessage(Component.translatable("message.tavern.salt.empty_hand"));
                    return InteractionResult.SUCCESS;
                }
            }
            if (clickedState.is(HOOKAH)) {
                if (!level.isClientSide()) {
                    ServerLevel hookahLevel = (ServerLevel) level;
                    BlockPos hookahPos = hit.getBlockPos();
                    BarrelKey hookahKey = new BarrelKey(hookahLevel, hookahPos.immutable());
                    long now = hookahLevel.getGameTime();
                    if (now < HOOKAH_COOLDOWNS.getOrDefault(hookahKey, 0L)) {
                        player.sendSystemMessage(Component.translatable("message.tavern.hookah.cooldown"));
                    } else {
                        HOOKAH_COOLDOWNS.put(hookahKey, now + 60L);
                        hookahLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            hookahPos.getX() + 0.5, hookahPos.getY() + 1.15, hookahPos.getZ() + 0.5,
                            8, 0.12, 0.16, 0.12, 0.015);
                        hookahLevel.playSound(null, hookahPos, TavernSounds.HOOKAH_BUBBLE,
                            SoundSource.BLOCKS, 0.7F, 0.9F + player.getRandom().nextFloat() * 0.2F);
                        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.SLOWNESS, 6 * 20, 0));
                        player.sendSystemMessage(Component.translatable("message.tavern.hookah.relaxed"));
                    }
                }
                return InteractionResult.SUCCESS;
            }
            if (clickedState.is(WINE_RACK)) {
                if (level.isClientSide()) return InteractionResult.SUCCESS;
                String rackItemId = rackItemId(heldStack.getItem());
                if (rackItemId != null) {
                    int slotIndex = !clickedState.getValue(TavernFurnitureBlock.SLOT_LEFT) ? 0
                        : !clickedState.getValue(TavernFurnitureBlock.SLOT_MIDDLE) ? 1
                        : !clickedState.getValue(TavernFurnitureBlock.SLOT_RIGHT) ? 2 : -1;
                    if (slotIndex < 0) {
                        player.sendSystemMessage(Component.translatable("message.tavern.rack_full"));
                        return InteractionResult.SUCCESS;
                    }
                    var slot = slotIndex == 0 ? TavernFurnitureBlock.SLOT_LEFT
                        : slotIndex == 1 ? TavernFurnitureBlock.SLOT_MIDDLE : TavernFurnitureBlock.SLOT_RIGHT;
                    if (!player.getAbilities().instabuild) heldStack.shrink(1);
                    level.setBlock(hit.getBlockPos(), clickedState.setValue(slot, true), 3);
                    RACK_ITEMS.put(new RackKey((ServerLevel) level, hit.getBlockPos().immutable(), slotIndex), heldStack.getItem());
                    saveFermentation(((ServerLevel) level).getServer());
                    level.playSound(null, hit.getBlockPos(), net.minecraft.sounds.SoundEvents.GLASS_PLACE,
                        SoundSource.BLOCKS, 0.7F, 1.0F);
                    player.sendSystemMessage(Component.translatable("message.tavern.rack_stored"));
                    return InteractionResult.SUCCESS;
                }
                if (heldStack.isEmpty()) {
                    int slotIndex = clickedState.getValue(TavernFurnitureBlock.SLOT_LEFT) ? 0
                        : clickedState.getValue(TavernFurnitureBlock.SLOT_MIDDLE) ? 1
                        : clickedState.getValue(TavernFurnitureBlock.SLOT_RIGHT) ? 2 : -1;
                    if (slotIndex < 0) return InteractionResult.PASS;
                    var slot = slotIndex == 0 ? TavernFurnitureBlock.SLOT_LEFT
                        : slotIndex == 1 ? TavernFurnitureBlock.SLOT_MIDDLE : TavernFurnitureBlock.SLOT_RIGHT;
                    level.setBlock(hit.getBlockPos(), clickedState.setValue(slot, false), 3);
                    Item storedItem = RACK_ITEMS.remove(new RackKey((ServerLevel) level,
                        hit.getBlockPos().immutable(), slotIndex));
                    var bottle = new net.minecraft.world.item.ItemStack(
                        storedItem == null ? ModItems.ALCOHOL_BOTTLE : storedItem);
                    saveFermentation(((ServerLevel) level).getServer());
                    if (!player.getInventory().add(bottle)) {
                        level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level,
                            player.getX(), player.getY() + 0.5, player.getZ(), bottle));
                    }
                    level.playSound(null, hit.getBlockPos(), net.minecraft.sounds.SoundEvents.GLASS_PLACE,
                        SoundSource.BLOCKS, 0.7F, 0.85F);
                    player.sendSystemMessage(Component.translatable("message.tavern.rack_removed"));
                    return InteractionResult.SUCCESS;
                }
                return InteractionResult.PASS;
            }

            if (!clickedState.is(FERMENTING_BARREL)) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide()) {
                return InteractionResult.PASS;
            }

            ServerLevel serverLevel = (ServerLevel) level;
            BlockPos pos = hit.getBlockPos().immutable();
            BarrelKey key = new BarrelKey(serverLevel, pos);
            var held = player.getItemInHand(hand);
            FermentationBatch batch = BATCHES.get(key);

            if (batch != null) {
                if (!batch.ready) {
                    player.sendSystemMessage(Component.translatable("message.tavern.fermenting",
                        Math.max(1, (batch.ticksRemaining + 1199) / 1200)));
                    return InteractionResult.SUCCESS;
                }
                if (!held.is(ModItems.ALCOHOL_BOTTLE)) {
                    player.sendSystemMessage(Component.translatable("message.tavern.need_bottle"));
                    return InteractionResult.SUCCESS;
                }

                if (ACTIVE_POURS.containsKey(key)) {
                    player.sendSystemMessage(Component.translatable("message.tavern.pouring"));
                    return InteractionResult.SUCCESS;
                }
                held.shrink(1);
                ACTIVE_POURS.put(key, new PouringBatch(batch.result, player.getUUID(), 32));
                serverLevel.setBlock(pos, serverLevel.getBlockState(pos)
                    .setValue(FermentingBarrelBlock.OPEN, true), 3);
                serverLevel.playSound(null, pos, TavernSounds.BARREL_POUR,
                    SoundSource.BLOCKS, 0.9F, 1.0F);
                player.sendSystemMessage(Component.translatable("message.tavern.pouring"));
                saveFermentation(serverLevel.getServer());
                return InteractionResult.SUCCESS;
            }

            if (held.is(ModItems.GRAPES) && held.getCount() >= 3) {
                startBatch(serverLevel, pos, key, player, held, ModItems.RED_WINE, 3,
                    "message.tavern.started_red_wine");
                return InteractionResult.SUCCESS;
            }
            if (held.is(Items.GLOW_BERRIES) && held.getCount() >= 3) {
                startBatch(serverLevel, pos, key, player, held, ModItems.BERRY_WINE, 3,
                    "message.tavern.started_berry_wine");
                return InteractionResult.SUCCESS;
            }
            if (held.is(Items.APPLE) && held.getCount() >= 3) {
                startBatch(serverLevel, pos, key, player, held, ModItems.CIDER, 3,
                    "message.tavern.started_cider");
                return InteractionResult.SUCCESS;
            }
            if (held.is(Items.HONEYCOMB) && held.getCount() >= 3) {
                startBatch(serverLevel, pos, key, player, held, ModItems.MEAD, 3,
                    "message.tavern.started_mead");
                return InteractionResult.SUCCESS;
            }

            player.sendSystemMessage(Component.translatable("message.tavern.barrel_instructions"));
            return InteractionResult.SUCCESS;
        });
    }


    public static String barrelMenuAction(ServerPlayer player, BlockPos pos, String action) {
        ServerLevel level = (ServerLevel) player.level();
        if (!level.getBlockState(pos).is(FERMENTING_BARREL)) return "Бочка не найдена";
        BarrelKey key = new BarrelKey(level, pos.immutable());
        FermentationBatch batch = BATCHES.get(key);
        if (action.equals("status")) {
            if (batch == null) return "Пустая бочка. Выбери рецепт ниже.";
            if (!batch.ready) return "Брожение: примерно " + Math.max(1, (batch.ticksRemaining + 1199) / 1200) + " мин. осталось.";
            return "Готово: " + new net.minecraft.world.item.ItemStack(batch.result).getHoverName().getString() + ". Нажми «Разлить».";
        }
        if (action.equals("pour")) {
            if (batch == null) return "Бочка пуста";
            if (!batch.ready) return "Брожение ещё не завершено";
            if (ACTIVE_POURS.containsKey(key)) return "Розлив уже выполняется";
            int slot = -1;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (player.getInventory().getItem(i).is(ModItems.ALCOHOL_BOTTLE)) { slot = i; break; }
            if (slot < 0) return "Нужна пустая бутылка для алкоголя";
            player.getInventory().getItem(slot).shrink(1);
            ACTIVE_POURS.put(key, new PouringBatch(batch.result, player.getUUID(), 32));
            level.setBlock(pos, level.getBlockState(pos).setValue(FermentingBarrelBlock.OPEN, true), 3);
            level.playSound(null, pos, TavernSounds.BARREL_POUR, SoundSource.BLOCKS, 0.9F, 1.0F);
            saveFermentation(level.getServer());
            return "Розлив начат...";
        }
        if (batch != null) return batch.ready ? "Сначала разлей готовый напиток" : "Бочка уже занята";
        Item ingredient = switch (action) { case "grapes" -> ModItems.GRAPES; case "berries" -> Items.GLOW_BERRIES; case "apple" -> Items.APPLE; case "honey" -> Items.HONEYCOMB; default -> null; };
        Item result = switch (action) { case "grapes" -> ModItems.RED_WINE; case "berries" -> ModItems.BERRY_WINE; case "apple" -> ModItems.CIDER; case "honey" -> ModItems.MEAD; default -> null; };
        if (ingredient == null || result == null) return "Неизвестный рецепт";
        int slot = -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) if (player.getInventory().getItem(i).is(ingredient) && player.getInventory().getItem(i).getCount() >= 3) { slot = i; break; }
        if (slot < 0) return "Нужно 3 ингредиента: " + new net.minecraft.world.item.ItemStack(ingredient).getHoverName().getString();
        startBatch(level, pos, key, player, player.getInventory().getItem(slot), result, 3,
            switch (action) { case "grapes" -> "message.tavern.started_red_wine"; case "berries" -> "message.tavern.started_berry_wine"; case "apple" -> "message.tavern.started_cider"; default -> "message.tavern.started_mead"; });
        return "Брожение началось!";
    }

    private static void startBatch(ServerLevel level, BlockPos pos, BarrelKey key,
                                   net.minecraft.world.entity.player.Player player,
                                   net.minecraft.world.item.ItemStack ingredients,
                                   Item result, int ingredientCount, String messageKey) {
        ingredients.shrink(ingredientCount);
        int duration = TavernEconomy.fermentationTime(player.getUUID(), FERMENTATION_TICKS);
        BATCHES.put(key, new FermentationBatch(result, duration));
        saveFermentation(level.getServer());
        level.playSound(null, pos, TavernSounds.BARREL_OPEN, SoundSource.BLOCKS, 0.8F, 1.0F);
        player.sendSystemMessage(Component.translatable(messageKey));
    }

    public static String rackItemId(Item item) {
        if (item == ModItems.ALE) return "tavern:ale";
        if (item == ModItems.CIDER) return "tavern:cider";
        if (item == ModItems.MEAD) return "tavern:mead";
        if (item == ModItems.STOUT) return "tavern:stout";
        if (item == ModItems.LAGER) return "tavern:lager";
        if (item == ModItems.PORTER) return "tavern:porter";
        if (item == ModItems.RED_WINE) return "tavern:red_wine";
        if (item == ModItems.BERRY_WINE) return "tavern:berry_wine";
        if (item == ModItems.RUM) return "tavern:rum";
        if (item == ModItems.WHISKEY) return "tavern:whiskey";
        if (item == ModItems.VODKA) return "tavern:vodka";
        if (item == ModItems.CHERRY_LIQUEUR) return "tavern:cherry_liqueur";
        if (item == ModItems.JAGERMEISTER) return "tavern:jagermeister";
        if (item == ModItems.RED_BULL) return "tavern:red_bull";
        if (item == ModItems.ALCOHOL_BOTTLE) return "tavern:alcohol_bottle";
        return null;
    }

    private static Item rackItem(String id) {
        return switch (id) {
            case "tavern:ale" -> ModItems.ALE;
            case "tavern:cider" -> ModItems.CIDER;
            case "tavern:mead" -> ModItems.MEAD;
            case "tavern:stout" -> ModItems.STOUT;
            case "tavern:lager" -> ModItems.LAGER;
            case "tavern:porter" -> ModItems.PORTER;
            case "tavern:red_wine" -> ModItems.RED_WINE;
            case "tavern:berry_wine" -> ModItems.BERRY_WINE;
            case "tavern:rum" -> ModItems.RUM;
            case "tavern:whiskey" -> ModItems.WHISKEY;
            case "tavern:vodka" -> ModItems.VODKA;
            case "tavern:cherry_liqueur" -> ModItems.CHERRY_LIQUEUR;
            case "tavern:jagermeister" -> ModItems.JAGERMEISTER;
            case "tavern:red_bull" -> ModItems.RED_BULL;
            case "tavern:alcohol_bottle" -> ModItems.ALCOHOL_BOTTLE;
            default -> null;
        };
    }

    public static int countStoredRackDrinks(ServerLevel level, BlockPos center, int radius) {
        int count = 0;
        int radiusSquared = radius * radius;
        for (Map.Entry<RackKey, Item> entry : RACK_ITEMS.entrySet()) {
            RackKey key = entry.getKey();
            if (key.level == level && key.pos.distSqr(center) <= radiusSquared
                    && level.getBlockState(key.pos).is(WINE_RACK)
                    && rackItemId(entry.getValue()) != null
                    && entry.getValue() != ModItems.ALCOHOL_BOTTLE) {
                count++;
            }
        }
        return count;
    }

    public static boolean takeDrinkFromRack(ServerLevel level, BlockPos center, Item requested) {
        for (Map.Entry<RackKey, Item> entry : List.copyOf(RACK_ITEMS.entrySet())) {
            RackKey key = entry.getKey();
            if (key.level != level || entry.getValue() != requested
                    || key.pos.distSqr(center) > 100
                    || !level.getBlockState(key.pos).is(WINE_RACK)) continue;
            BlockState state = level.getBlockState(key.pos);
            var property = switch (key.slot) {
                case 0 -> TavernFurnitureBlock.SLOT_LEFT;
                case 1 -> TavernFurnitureBlock.SLOT_MIDDLE;
                default -> TavernFurnitureBlock.SLOT_RIGHT;
            };
            if (!state.getValue(property)) {
                RACK_ITEMS.remove(key);
                continue;
            }
            level.setBlock(key.pos, state.setValue(property, false), 3);
            RACK_ITEMS.remove(key);
            saveFermentation(level.getServer());
            level.playSound(null, key.pos, net.minecraft.sounds.SoundEvents.GLASS_PLACE,
                SoundSource.BLOCKS, 0.55F, 0.8F);
            return true;
        }
        return false;
    }

    private static String resultId(Item item) {
        if (item == ModItems.RED_WINE) return "tavern:red_wine";
        if (item == ModItems.BERRY_WINE) return "tavern:berry_wine";
        if (item == ModItems.CIDER) return "tavern:cider";
        if (item == ModItems.MEAD) return "tavern:mead";
        throw new IllegalArgumentException("Unsupported fermentation result: " + item);
    }

    public static synchronized void loadFermentation(MinecraftServer server) {
        fermentationFile = server.getWorldPath(LevelResource.ROOT).resolve("tavern-fermentation.properties");
        BATCHES.clear();
        ACTIVE_POURS.clear();
        RACK_ITEMS.clear();
        saveTickCounter = 0;
        if (!Files.exists(fermentationFile)) return;

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(fermentationFile)) {
            properties.load(input);
            int count = Integer.parseInt(properties.getProperty("count", "0"));
            for (int i = 0; i < count; i++) {
                String prefix = "batch." + i + ".";
                String dimension = properties.getProperty(prefix + "dimension");
                String resultId = properties.getProperty(prefix + "result");
                if (dimension == null || resultId == null) continue;
                Item result = switch (resultId) {
                    case "tavern:red_wine" -> ModItems.RED_WINE;
                    case "tavern:berry_wine" -> ModItems.BERRY_WINE;
                    case "tavern:cider" -> ModItems.CIDER;
                    case "tavern:mead" -> ModItems.MEAD;
                    default -> null;
                };
                if (result == null) continue;

                int x = Integer.parseInt(properties.getProperty(prefix + "x"));
                int y = Integer.parseInt(properties.getProperty(prefix + "y"));
                int z = Integer.parseInt(properties.getProperty(prefix + "z"));
                int remaining = Math.max(0, Integer.parseInt(properties.getProperty(prefix + "remaining", "0")));
                boolean ready = Boolean.parseBoolean(properties.getProperty(prefix + "ready", "false"));

                for (ServerLevel level : server.getAllLevels()) {
                    if (!level.dimension().toString().equals(dimension)) continue;
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.getBlockState(pos).is(FERMENTING_BARREL)) {
                        FermentationBatch batch = new FermentationBatch(result, remaining);
                        batch.ready = ready || remaining <= 0;
                        BATCHES.put(new BarrelKey(level, pos), batch);
                    }
                    break;
                }
            }
            int rackCount = Integer.parseInt(properties.getProperty("rackCount", "0"));
            for (int i = 0; i < rackCount; i++) {
                String prefix = "rack." + i + ".";
                String dimension = properties.getProperty(prefix + "dimension");
                String itemId = properties.getProperty(prefix + "item");
                if (dimension == null || itemId == null) continue;
                Item item = rackItem(itemId);
                if (item == null) continue;
                int x = Integer.parseInt(properties.getProperty(prefix + "x"));
                int y = Integer.parseInt(properties.getProperty(prefix + "y"));
                int z = Integer.parseInt(properties.getProperty(prefix + "z"));
                int slot = Integer.parseInt(properties.getProperty(prefix + "slot", "0"));
                for (ServerLevel level : server.getAllLevels()) {
                    if (!level.dimension().toString().equals(dimension)) continue;
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.getBlockState(pos).is(WINE_RACK)) {
                        RACK_ITEMS.put(new RackKey(level, pos, slot), item);
                    }
                    break;
                }
            }
            int pourCount = Integer.parseInt(properties.getProperty("pourCount", "0"));
            for (int i = 0; i < pourCount; i++) {
                String prefix = "pour." + i + ".";
                String dimension = properties.getProperty(prefix + "dimension");
                String resultId = properties.getProperty(prefix + "result");
                String playerId = properties.getProperty(prefix + "player");
                if (dimension == null || resultId == null || playerId == null) continue;
                Item result = switch (resultId) {
                    case "tavern:red_wine" -> ModItems.RED_WINE;
                    case "tavern:berry_wine" -> ModItems.BERRY_WINE;
                    case "tavern:cider" -> ModItems.CIDER;
                    case "tavern:mead" -> ModItems.MEAD;
                    default -> null;
                };
                if (result == null) continue;
                int x = Integer.parseInt(properties.getProperty(prefix + "x"));
                int y = Integer.parseInt(properties.getProperty(prefix + "y"));
                int z = Integer.parseInt(properties.getProperty(prefix + "z"));
                int remaining = Math.max(1, Integer.parseInt(properties.getProperty(prefix + "remaining", "1")));
                for (ServerLevel level : server.getAllLevels()) {
                    if (!level.dimension().toString().equals(dimension)) continue;
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.getBlockState(pos).is(FERMENTING_BARREL)) {
                        ACTIVE_POURS.put(new BarrelKey(level, pos),
                            new PouringBatch(result, java.util.UUID.fromString(playerId), remaining));
                        level.setBlock(pos, level.getBlockState(pos).setValue(FermentingBarrelBlock.OPEN, true), 3);
                    }
                    break;
                }
            }
        } catch (IOException | NumberFormatException exception) {
            System.err.println("[Tavern Mod] Could not load fermentation data: " + exception.getMessage());
        }
    }

    public static synchronized void saveFermentation(MinecraftServer server) {
        if (fermentationFile == null) {
            fermentationFile = server.getWorldPath(LevelResource.ROOT).resolve("tavern-fermentation.properties");
        }
        Properties properties = new Properties();
        int index = 0;
        for (Map.Entry<BarrelKey, FermentationBatch> entry : BATCHES.entrySet()) {
            BarrelKey key = entry.getKey();
            FermentationBatch batch = entry.getValue();
            String prefix = "batch." + index++ + ".";
            properties.setProperty(prefix + "dimension", key.level.dimension().toString());
            properties.setProperty(prefix + "x", Integer.toString(key.pos.getX()));
            properties.setProperty(prefix + "y", Integer.toString(key.pos.getY()));
            properties.setProperty(prefix + "z", Integer.toString(key.pos.getZ()));
            properties.setProperty(prefix + "result", resultId(batch.result));
            properties.setProperty(prefix + "remaining", Integer.toString(batch.ticksRemaining));
            properties.setProperty(prefix + "ready", Boolean.toString(batch.ready));
        }
        properties.setProperty("count", Integer.toString(index));
        int pourIndex = 0;
        for (Map.Entry<BarrelKey, PouringBatch> entry : ACTIVE_POURS.entrySet()) {
            BarrelKey key = entry.getKey();
            PouringBatch pour = entry.getValue();
            String prefix = "pour." + pourIndex++ + ".";
            properties.setProperty(prefix + "dimension", key.level.dimension().toString());
            properties.setProperty(prefix + "x", Integer.toString(key.pos.getX()));
            properties.setProperty(prefix + "y", Integer.toString(key.pos.getY()));
            properties.setProperty(prefix + "z", Integer.toString(key.pos.getZ()));
            properties.setProperty(prefix + "result", resultId(pour.result));
            properties.setProperty(prefix + "player", pour.playerId.toString());
            properties.setProperty(prefix + "remaining", Integer.toString(pour.ticksRemaining));
        }
        properties.setProperty("pourCount", Integer.toString(pourIndex));
        int rackIndex = 0;
        for (Map.Entry<RackKey, Item> entry : RACK_ITEMS.entrySet()) {
            RackKey key = entry.getKey();
            String prefix = "rack." + rackIndex++ + ".";
            properties.setProperty(prefix + "dimension", key.level.dimension().toString());
            properties.setProperty(prefix + "x", Integer.toString(key.pos.getX()));
            properties.setProperty(prefix + "y", Integer.toString(key.pos.getY()));
            properties.setProperty(prefix + "z", Integer.toString(key.pos.getZ()));
            properties.setProperty(prefix + "slot", Integer.toString(key.slot));
            properties.setProperty(prefix + "item", rackItemId(entry.getValue()));
        }
        properties.setProperty("rackCount", Integer.toString(rackIndex));

        Path temporaryFile = fermentationFile.resolveSibling(fermentationFile.getFileName() + ".tmp");
        try {
            Files.createDirectories(fermentationFile.getParent());
            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                properties.store(output, "Tavern Mod fermentation batches");
            }
            try {
                Files.move(temporaryFile, fermentationFile,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temporaryFile, fermentationFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            System.err.println("[Tavern Mod] Could not save fermentation data: " + exception.getMessage());
        }
    }

    private static void tickFermentation(MinecraftServer server) {
        generateQueuedHerbChunk();
        Iterator<Map.Entry<BarrelKey, FermentationBatch>> iterator = BATCHES.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BarrelKey, FermentationBatch> entry = iterator.next();
            BarrelKey key = entry.getKey();
            FermentationBatch batch = entry.getValue();

            if (!key.level.getBlockState(key.pos).is(FERMENTING_BARREL)) {
                iterator.remove();
                continue;
            }
            if (!batch.ready && --batch.ticksRemaining <= 0) {
                batch.ready = true;
                key.level.playSound(null, key.pos, TavernSounds.BARREL_BUBBLE,
                    SoundSource.BLOCKS, 0.8F, 1.0F);
            }
        }
        Iterator<Map.Entry<BarrelKey, PouringBatch>> pours = ACTIVE_POURS.entrySet().iterator();
        while (pours.hasNext()) {
            Map.Entry<BarrelKey, PouringBatch> entry = pours.next();
            BarrelKey key = entry.getKey();
            PouringBatch pour = entry.getValue();
            if (--pour.ticksRemaining % 4 == 0) {
                net.minecraft.core.Direction facing = key.level.getBlockState(key.pos).hasProperty(FermentingBarrelBlock.FACING)
                    ? key.level.getBlockState(key.pos).getValue(FermentingBarrelBlock.FACING)
                    : net.minecraft.core.Direction.NORTH;
                double x = key.pos.getX() + 0.5 + facing.getStepX() * 0.56;
                double y = key.pos.getY() + 0.48;
                double z = key.pos.getZ() + 0.5 + facing.getStepZ() * 0.56;
                key.level.sendParticles(net.minecraft.core.particles.ParticleTypes.FALLING_WATER,
                    x, y, z, 3, 0.025, 0.025, 0.025, 0.01);
                key.level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH,
                    x, y - 0.12, z, 1, 0.035, 0.015, 0.035, 0.01);
            }
            if (pour.ticksRemaining <= 0) {
                pours.remove();
                BATCHES.remove(key);
                saveFermentation(server);
                var finishedDrink = new net.minecraft.world.item.ItemStack(pour.result);
                net.minecraft.server.level.ServerPlayer recipient = server.getPlayerList().getPlayer(pour.playerId);
                if (recipient != null) {
                    if (!recipient.addItem(finishedDrink)) {
                        key.level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(key.level,
                            key.pos.getX() + 0.5, key.pos.getY() + 1.0, key.pos.getZ() + 0.5, finishedDrink));
                    }
                    recipient.sendSystemMessage(Component.translatable("message.tavern.wine_ready"));
                } else {
                    key.level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(key.level,
                        key.pos.getX() + 0.5, key.pos.getY() + 1.0, key.pos.getZ() + 0.5, finishedDrink));
                }
                if (key.level.getBlockState(key.pos).is(FERMENTING_BARREL)) {
                    key.level.setBlock(key.pos, key.level.getBlockState(key.pos)
                        .setValue(FermentingBarrelBlock.OPEN, false), 3);
                    key.level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH,
                        key.pos.getX() + 0.5, key.pos.getY() + 0.35, key.pos.getZ() + 0.5,
                        10, 0.18, 0.04, 0.18, 0.03);
                }
            }
        }
        if (++saveTickCounter >= 100) {
            saveTickCounter = 0;
            saveFermentation(server);
        }
    }

    private static void generateQueuedHerbChunk() {
        HerbChunkKey key = HERB_CHUNKS.pollFirst();
        if (key == null) return;
        QUEUED_HERB_CHUNKS.remove(key);

        ServerLevel world = key.level;
        // A queued chunk may have unloaded before the server tick processes it.
        // Never force-load chunks just to place a decorative herb plant.
        BlockPos chunkProbe = new BlockPos(key.chunkX * 16, world.getMinY(), key.chunkZ * 16);
        if (!world.hasChunkAt(chunkProbe)) return;

        int minX = key.chunkX * 16;
        int minZ = key.chunkZ * 16;
        for (int attempt = 0; attempt < 4; attempt++) {
            int x = minX + world.getRandom().nextInt(16);
            int z = minZ + world.getRandom().nextInt(16);
            int y = world.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos groundPos = new BlockPos(x, y - 1, z);
            BlockPos plantPos = groundPos.above();
            BlockState ground = world.getBlockState(groundPos);
            if ((ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT)
                    || ground.is(Blocks.COARSE_DIRT) || ground.is(Blocks.PODZOL)
                    || ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.MYCELIUM))
                    && world.getBlockState(plantPos).isAir()
                    && HERB_PLANT.defaultBlockState().canSurvive(world, plantPos)) {
                world.setBlock(plantPos, HERB_PLANT.defaultBlockState(), 3);
                return;
            }
        }
    }

    private record HerbChunkKey(ServerLevel level, int chunkX, int chunkZ) {}
    private record BarrelKey(ServerLevel level, BlockPos pos) {}
    private record RackKey(ServerLevel level, BlockPos pos, int slot) {}

    private static final class PouringBatch {
        private final Item result;
        private final java.util.UUID playerId;
        private int ticksRemaining;

        private PouringBatch(Item result, java.util.UUID playerId, int ticksRemaining) {
            this.result = result;
            this.playerId = playerId;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class FermentationBatch {
        private final Item result;
        private int ticksRemaining;
        private boolean ready;

        private FermentationBatch(Item result, int ticksRemaining) {
            this.result = result;
            this.ticksRemaining = ticksRemaining;
        }
    }
}
