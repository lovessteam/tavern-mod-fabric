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
    public static final Item TAVERN_COIN = register("tavern_coin");
    public static final Item WOODEN_MUG = register("wooden_mug");
    public static final Item ALCOHOL_BOTTLE = register("alcohol_bottle");
    public static final Item GRAPES = registerFood("grapes", 2, 0.3F);
    public static final Item MAGIC_SALT = register("magic_salt");
    public static final Item HERB_LEAF = register("herb_leaf");
    public static final Item JOINT = registerJoint();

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

    private static Item registerJoint() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "joint");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build();
        List<MobEffectInstance> effects = List.of(
            new MobEffectInstance(MobEffects.SPEED, 45 * 20, 0),
            new MobEffectInstance(MobEffects.JUMP_BOOST, 30 * 20, 1),
            new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 20, 0),
            new MobEffectInstance(MobEffects.NAUSEA, 18 * 20, 0)
        );
        Consumable consumable = Consumable.builder().consumeSeconds(2.0F)
            .animation(ItemUseAnimation.EAT).sound(SoundEvents.GENERIC_EAT)
            .onConsume(new ApplyStatusEffectsConsumeEffect(effects, 1.0F)).build();
        Item item = new Item(new Item.Properties().setId(key).food(food, consumable));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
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

    private static Item registerFood(String path, int nutrition, float saturation) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
        Item item = new Item(new Item.Properties().setId(key).food(food));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static Item register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = new Item(new Item.Properties().setId(key));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }
}
