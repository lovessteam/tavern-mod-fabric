package ru.tavernmod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public final class ModItems {
    private static final Map<UUID, Integer> ALCOHOL_DRINK_COUNTS = new HashMap<>();
    private static final Map<UUID, JointUseState> JOINT_USE_COUNTS = new HashMap<>();
    private static final Map<UUID, LsdUseState> LSD_USE_COUNTS = new HashMap<>();
    private static final Map<UUID, Map<String, TrackedUseState>> OTHER_USE_COUNTS = new HashMap<>();
    public static final Item TAVERN_COIN = register("tavern_coin");
    public static final Item WOODEN_MUG = register("wooden_mug");
    public static final Item ALCOHOL_BOTTLE = register("alcohol_bottle");
    public static final Item GRAPES = registerFood("grapes", 2, 0.3F);
    public static final Item MAGIC_SALT = registerMagicSalt();
    public static final Item HERB_LEAF = register("herb_leaf");
    public static final Item JOINT = registerJoint();
    public static final Item LSD = registerLsd();
    public static final Item DOUBLE_CUP = register("double_cup");
    public static final Item CODEINE = registerCodeine();
    public static final Item SPRITE = registerSprite();
    public static final Item LEAN = registerDrink("lean", 2, 0.3F, 0, 0, 0, 0);

    // Alcoholic beverages contribute to a cumulative intoxication/liver-damage counter.
    public static final Item ALE = registerDrink("ale", 1, 0.2F, 0, 0, 0, 0);
    public static final Item CIDER = registerDrink("cider", 2, 0.3F, 0, 0, 0, 0);
    public static final Item MEAD = registerDrink("mead", 2, 0.4F, 0, 0, 0, 0);
    public static final Item STOUT = registerDrink("stout", 2, 0.4F, 0, 0, 0, 0);
    public static final Item LAGER = registerDrink("lager", 2, 0.3F, 0, 0, 0, 0);
    public static final Item PORTER = registerDrink("porter", 2, 0.4F, 0, 0, 0, 0);
    public static final Item RED_WINE = registerDrink("red_wine", 1, 0.2F, 0, 0, 0, 0);
    public static final Item BERRY_WINE = registerDrink("berry_wine", 2, 0.3F, 0, 0, 0, 0);
    public static final Item CHERRY_LIQUEUR = registerDrink("cherry_liqueur", 2, 0.2F, 0, 0, 0, 0);
    public static final Item JAGERMEISTER = registerDrink("jagermeister", 1, 0.1F, 0, 0, 0, 0);
    public static final Item RUM = registerDrink("rum", 1, 0.1F, 0, 0, 0, 0);
    public static final Item WHISKEY = registerDrink("whiskey", 1, 0.1F, 0, 0, 0, 0);
    public static final Item VODKA = registerDrink("vodka", 1, 0.1F, 0, 0, 0, 0);
    public static final Item RED_BULL = registerEnergyDrink();

    public static final Item TAVERN_STEW = registerFood("tavern_stew", 8, 0.8F);
    public static final Item MEAT_PIE = registerFood("meat_pie", 7, 0.7F);
    public static final Item BERRY_TART = registerFood("berry_tart", 6, 0.6F);
    public static final Item HONEY_BREAD = registerFood("honey_bread", 5, 0.6F);

    private ModItems() {
    }

    public static void initialize() {
        // Loading this class registers all tavern items.
    }

    private static Item registerDrink(String path, int nutrition, float saturation,
                                      int nauseaSeconds, int slownessSeconds, int weaknessSeconds, int slownessLevel) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder()
            .nutrition(nutrition)
            .saturationModifier(saturation)
            .alwaysEdible()
            .build();
        List<MobEffectInstance> effects = new ArrayList<>();
        if ("lean".equals(path)) {
            effects.add(new MobEffectInstance(MobEffects.NIGHT_VISION, 90 * 20, 0));
            effects.add(new MobEffectInstance(MobEffects.HASTE, 90 * 20, 0));
        }
        if (nauseaSeconds > 0) effects.add(new MobEffectInstance(MobEffects.NAUSEA, nauseaSeconds * 20, 0));
        if (slownessSeconds > 0) effects.add(new MobEffectInstance(MobEffects.SLOWNESS, slownessSeconds * 20, slownessLevel));
        if (weaknessSeconds > 0) effects.add(new MobEffectInstance(MobEffects.WEAKNESS, weaknessSeconds * 20, 0));
        Consumable consumable = Consumable.builder()
            .consumeSeconds(1.6F)
            .animation(ItemUseAnimation.DRINK)
            .sound(SoundEvents.GENERIC_DRINK)
            .onConsume(new ApplyStatusEffectsConsumeEffect(effects, 1.0F))
            .build();
        Item item = new AlcoholDrinkItem(new Item.Properties().setId(key).food(food, consumable), path);
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static final class AlcoholDrinkItem extends Item {
        private final String drinkId;

        private AlcoholDrinkItem(Properties properties, String drinkId) {
            super(properties);
            this.drinkId = drinkId;
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack result = super.finishUsingItem(stack, level, entity);
            if (!level.isClientSide() && entity instanceof Player player) {
                int count = ALCOHOL_DRINK_COUNTS.merge(player.getUUID(), 1, Integer::sum);
                if (count <= 3) {
                    applyDrinkBonus(player, drinkId);
                }
                if (count == 4) {
                    player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 12 * 20, 0));
                    player.sendSystemMessage(Component.translatable("message.tavern.alcohol.warning"));
                } else if (count >= 5 && count < 8) {
                    player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 15 * 20, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 20, 0));
                } else if (count == 8) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 20, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.WITHER, 30 * 20, 1));
                    player.sendSystemMessage(Component.translatable("message.tavern.alcohol.liver_failure"));
                    grantAdvancement((ServerLevel) level, player, "iron_stomach");
                    grantAdvancement((ServerLevel) level, player, "never_again");
                } else if (count > 8) {
                    // Continued drinking prolongs the potentially fatal liver-failure episode.
                    player.addEffect(new MobEffectInstance(MobEffects.WITHER, 30 * 20, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 20, 1));
                }
            }
            return result;
        }
    }

    private static void applyDrinkBonus(Player player, String drinkId) {
        switch (drinkId) {
            case "jagermeister" -> {
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 35 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 0));
            }
            case "mead" -> player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30 * 20, 0));
            case "cider" -> player.addEffect(new MobEffectInstance(MobEffects.SPEED, 35 * 20, 0));
            case "red_wine" -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 30 * 20, 0));
            case "berry_wine" -> {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 60 * 20, 0));
            }
            case "cherry_liqueur" -> player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 25 * 20, 0));
            case "rum" -> {
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 30 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 30 * 20, 0));
            }
            case "whiskey" -> {
                player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 25 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 20 * 20, 0));
            }
            case "vodka" -> {
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 25 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.HASTE, 25 * 20, 0));
            }
            case "ale", "stout", "lager", "porter" -> {
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 12 * 20, 0));
            }
            default -> {
            }
        }
    }

    private static Item registerMagicSalt() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "magic_salt");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder()
            .nutrition(0)
            .saturationModifier(0.0F)
            .alwaysEdible()
            .build();
        List<MobEffectInstance> effects = List.of(
            new MobEffectInstance(MobEffects.NIGHT_VISION, 5 * 60 * 20, 0),
            new MobEffectInstance(MobEffects.STRENGTH, 2 * 60 * 20, 0)
        );
        Consumable consumable = Consumable.builder()
            .consumeSeconds(1.2F)
            .animation(ItemUseAnimation.EAT)
            .sound(SoundEvents.GENERIC_EAT)
            .onConsume(new ApplyStatusEffectsConsumeEffect(effects, 1.0F))
            .build();
        Item item = new TrackedConsumableItem(new Item.Properties().setId(key).food(food, consumable), "magic salt");
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }



    private static Item registerSprite() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "sprite");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder()
            .nutrition(2)
            .saturationModifier(0.3F)
            .alwaysEdible()
            .build();
        List<MobEffectInstance> effects = List.of(
            new MobEffectInstance(MobEffects.INSTANT_HEALTH, 1, 0)
        );
        Consumable consumable = Consumable.builder()
            .consumeSeconds(1.6F)
            .animation(ItemUseAnimation.DRINK)
            .sound(SoundEvents.GENERIC_DRINK)
            .onConsume(new ApplyStatusEffectsConsumeEffect(effects, 1.0F))
            .build();
        Item item = new SpriteItem(new Item.Properties().setId(key).food(food, consumable));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static final class SpriteItem extends Item {
        private SpriteItem(Properties properties) {
            super(properties);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            boolean needsHealing = entity.getHealth() < entity.getMaxHealth();
            ItemStack result = super.finishUsingItem(stack, level, entity);
            if (needsHealing && level instanceof ServerLevel serverLevel && entity instanceof Player player) {
                grantAdvancement(serverLevel, player, "first_aid");
            }
            return result;
        }
    }

    private static Item registerCodeine() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "codeine");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build();
        Consumable consumable = Consumable.builder().consumeSeconds(1.6F)
            .animation(ItemUseAnimation.EAT).sound(SoundEvents.GENERIC_EAT).build();
        Item item = new TrackedConsumableItem(new Item.Properties().setId(key).food(food, consumable), "codeine");
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static final class TrackedConsumableItem extends Item {
        private final String itemName;

        private TrackedConsumableItem(Properties properties, String itemName) {
            super(properties);
            this.itemName = itemName;
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack result = super.finishUsingItem(stack, level, entity);
            if (!level.isClientSide() && entity instanceof Player player && level instanceof ServerLevel serverLevel) {
                long now = level.getGameTime();
                TrackedUseState state = OTHER_USE_COUNTS.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>())
                    .computeIfAbsent(itemName, ignored -> new TrackedUseState());
                long elapsed = Math.max(0, now - state.lastUse);
                if (state.lastUse == 0 || elapsed > 2400) state.count = 0;
                else if (elapsed >= 1200) state.count = Math.max(0, state.count - (int)(elapsed / 1200));
                state.count++;
                state.lastUse = now;

                if (state.count >= 2) {
                    player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 12 * 20, state.count >= 4 ? 1 : 0));
                }
                if (state.count >= 3) {
                    player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 20, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 4 * 20, 0));
                    if ("magic salt".equals(itemName)) {
                        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 6 * 20, 0));
                    }
                    if (state.count >= 4) player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 12 * 20, 0));
                    if (state.count >= 3) grantAdvancement(serverLevel, player, "codeine".equals(itemName) ? "bad_company" : "too_much_magic");
                    if (state.count >= 4) grantAdvancement(serverLevel, player, "overdid_it");
                    if (state.count >= 6) grantAdvancement(serverLevel, player, "never_again");
                    if (serverLevel.getRandom().nextBoolean()) showPaleApparition(serverLevel, player);
                    if (state.count == 3) player.sendSystemMessage(Component.literal("You feel unwell. Something is watching you..."));
                    if (state.count == 5) player.sendSystemMessage(Component.literal("The Pale is getting closer."));
                }
                if (state.count >= 6) {
                    player.addEffect(new MobEffectInstance(MobEffects.WITHER, 10 * 20, 0));
                }
            }
            return result;
        }
    }

    private static final class TrackedUseState {
        private int count;
        private long lastUse;
    }

    private static Item registerJoint() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "joint");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build();
        List<MobEffectInstance> effects = List.of(
            new MobEffectInstance(MobEffects.SPEED, 45 * 20, 0),
            new MobEffectInstance(MobEffects.JUMP_BOOST, 30 * 20, 1),
            new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 20, 0)
        );
        Consumable consumable = Consumable.builder().consumeSeconds(2.0F)
            .animation(ItemUseAnimation.EAT).sound(SoundEvents.GENERIC_EAT)
            .onConsume(new ApplyStatusEffectsConsumeEffect(effects, 1.0F)).build();
        Item item = new JointItem(new Item.Properties().setId(key).food(food, consumable));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static final class JointItem extends Item {
        private JointItem(Properties properties) { super(properties); }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack result = super.finishUsingItem(stack, level, entity);
            if (!level.isClientSide() && entity instanceof Player player && level instanceof ServerLevel serverLevel) {
                long now = level.getGameTime();
                JointUseState state = JOINT_USE_COUNTS.computeIfAbsent(player.getUUID(), ignored -> new JointUseState());
                long elapsed = Math.max(0, now - state.lastUse);
                if (state.lastUse == 0 || elapsed > 2400) state.count = 0;
                else if (elapsed >= 1200) state.count = Math.max(0, state.count - (int)(elapsed / 1200));
                state.count++;
                state.lastUse = now;

                if (state.count >= 2) {
                    player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 12 * 20, state.count >= 4 ? 1 : 0));
                }
                if (state.count >= 3) {
                    player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 3 * 20, 0));
                    if (state.count >= 4) player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 8 * 20, 0));
                    if (serverLevel.getRandom().nextBoolean()) showPaleApparition(serverLevel, player);
                    if (state.count >= 3) grantAdvancement(serverLevel, player, "green_marathon");
                    if (state.count == 3) player.sendSystemMessage(Component.translatable("message.tavern.joint.hallucinations"));
                    if (state.count == 5) player.sendSystemMessage(Component.translatable("message.tavern.joint.pale"));
                }
            }
            return result;
        }
    }

    public static void grantAdvancement(ServerLevel level, Player player, String advancementId) {
        if (player instanceof ServerPlayer serverPlayer) {
            var advancement = level.getServer().getAdvancements().get(
                Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, advancementId));
            if (advancement != null) serverPlayer.getAdvancements().award(advancement, "unlock");
        }
    }

    private static void showPaleApparition(ServerLevel level, Player player) {
        Vec3 look = player.getLookAngle().normalize();
        double distance = 3.0 + level.getRandom().nextDouble() * 1.5;
        double cx = player.getX() + look.x * distance;
        double cy = player.getY() + 0.1;
        double cz = player.getZ() + look.z * distance;
        // A brief, non-interactive particle silhouette: the Pale is only a hallucination.
        double[][] points = {
            {0, 1.65, 0}, {0, 1.25, 0}, {0, 0.9, 0},
            {-0.28, 1.2, 0}, {0.28, 1.2, 0},
            {-0.16, 0.35, 0}, {0.16, 0.35, 0}
        };
        for (double[] point : points) {
            level.sendParticles(ParticleTypes.SOUL, cx + point[0], cy + point[1], cz + point[2],
                2, 0.035, 0.05, 0.035, 0.0);
            level.sendParticles(ParticleTypes.CLOUD, cx + point[0], cy + point[1], cz + point[2],
                1, 0.045, 0.06, 0.045, 0.0);
        }
    }

    private static final class JointUseState {
        private int count;
        private long lastUse;
    }


    private static Item registerLsd() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "lsd");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build();
        Consumable consumable = Consumable.builder().consumeSeconds(1.2F)
            .animation(ItemUseAnimation.EAT).sound(SoundEvents.GENERIC_EAT).build();
        Item item = new LsdItem(new Item.Properties().setId(key).food(food, consumable));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static final class LsdItem extends Item {
        private LsdItem(Properties properties) { super(properties); }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack result = super.finishUsingItem(stack, level, entity);
            if (!level.isClientSide() && entity instanceof Player player && level instanceof ServerLevel serverLevel) {
                long now = level.getGameTime();
                long timeOfDay = Math.floorMod(serverLevel.getOverworldClockTime(), 24000L);
                if (timeOfDay >= 13000L && timeOfDay < 23000L) {
                    grantAdvancement(serverLevel, player, "night_experiment");
                }
                LsdUseState state = LSD_USE_COUNTS.computeIfAbsent(player.getUUID(), ignored -> new LsdUseState());
                long elapsed = Math.max(0, now - state.lastUse);
                if (state.lastUse == 0 || elapsed > 3600) state.count = 0;
                else if (elapsed >= 1200) state.count = Math.max(0, state.count - (int)(elapsed / 1200));
                state.count++;
                state.lastUse = now;

                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 35 * 20, 0));
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * 20, 0));
                if (state.count >= 2) player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 18 * 20, state.count >= 4 ? 1 : 0));
                if (state.count >= 3) {
                    grantAdvancement(serverLevel, player, "where_world");
                    player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 4 * 20, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 12 * 20, 0));
                }
                if (state.count >= 4) {
                    player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 2 * 20, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 12 * 20, 0));
                }
                if (state.count == 1) player.sendSystemMessage(Component.translatable("message.tavern.lsd.first"));
                else if (state.count == 3) player.sendSystemMessage(Component.translatable("message.tavern.lsd.strong"));
                else if (state.count >= 5) player.sendSystemMessage(Component.translatable("message.tavern.lsd.overload"));
                for (int i = 0; i < 28; i++) {
                    double angle = (Math.PI * 2.0 * i) / 28.0;
                    double radius = 0.7 + serverLevel.getRandom().nextDouble() * 1.2;
                    double x = player.getX() + Math.cos(angle) * radius;
                    double y = player.getY() + 0.3 + serverLevel.getRandom().nextDouble() * 1.8;
                    double z = player.getZ() + Math.sin(angle) * radius;
                    serverLevel.sendParticles(ParticleTypes.WITCH, x, y, z, 1, 0.02, 0.02, 0.02, 0.0);
                    if (i % 3 == 0) serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0.01, 0.01, 0.01, 0.0);
                }
            }
            return result;
        }
    }

    private static final class LsdUseState {
        private int count;
        private long lastUse;
    }

    private static Item registerEnergyDrink() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "red_bull");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible().build();
        List<MobEffectInstance> effects = List.of(
            new MobEffectInstance(MobEffects.SPEED, 45 * 20, 0),
            new MobEffectInstance(MobEffects.HASTE, 30 * 20, 0)
        );
        Consumable consumable = Consumable.builder()
            .consumeSeconds(1.6F)
            .animation(ItemUseAnimation.DRINK)
            .sound(SoundEvents.GENERIC_DRINK)
            .onConsume(new ApplyStatusEffectsConsumeEffect(effects, 1.0F))
            .build();
        Item item = new Item(new Item.Properties().setId(key).food(food, consumable));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static final class TavernFoodItem extends Item {
        private TavernFoodItem(Properties properties) {
            super(properties);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack result = super.finishUsingItem(stack, level, entity);
            if (!level.isClientSide() && entity instanceof Player player) {
                Integer currentCount = ALCOHOL_DRINK_COUNTS.get(player.getUUID());
                if (currentCount != null && currentCount > 0) {
                    int reducedCount = Math.max(0, currentCount - 2);
                    if (reducedCount == 0) {
                        ALCOHOL_DRINK_COUNTS.remove(player.getUUID());
                    } else {
                        ALCOHOL_DRINK_COUNTS.put(player.getUUID(), reducedCount);
                    }
                }
            }
            return result;
        }
    }

    private static Item registerFood(String path, int nutrition, float saturation) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
        Item item = new TavernFoodItem(new Item.Properties().setId(key).food(food));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static Item register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = new Item(new Item.Properties().setId(key));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }
}
