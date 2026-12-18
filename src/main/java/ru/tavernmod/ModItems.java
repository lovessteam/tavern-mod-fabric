package ru.tavernmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public final class ModItems {
    public static final Item TAVERN_COIN = register("tavern_coin");
    public static final Item WOODEN_MUG = register("wooden_mug");
    public static final Item ALCOHOL_BOTTLE = register("alcohol_bottle");
    public static final Item GRAPES = registerFood("grapes", 2, 0.3F);

    // Mild drinks: short nausea and a little sluggishness.
    public static final Item ALE = registerDrink("ale", 1, 0.2F, 15, 8, 0, 0);
    public static final Item CIDER = registerDrink("cider", 2, 0.3F, 18, 9, 0, 0);
    public static final Item MEAD = registerDrink("mead", 2, 0.4F, 20, 10, 0, 0);
    public static final Item STOUT = registerDrink("stout", 2, 0.4F, 22, 11, 0, 0);
    public static final Item LAGER = registerDrink("lager", 2, 0.3F, 15, 8, 0, 0);
    public static final Item PORTER = registerDrink("porter", 2, 0.4F, 22, 11, 0, 0);

    // Wines and liqueurs have a stronger and longer intoxication effect.
    public static final Item RED_WINE = registerDrink("red_wine", 1, 0.2F, 30, 15, 0, 0);
    public static final Item BERRY_WINE = registerDrink("berry_wine", 2, 0.3F, 28, 14, 0, 0);
    public static final Item CHERRY_LIQUEUR = registerDrink("cherry_liqueur", 2, 0.2F, 32, 16, 5, 0);
    public static final Item JAGERMEISTER = registerDrink("jagermeister", 1, 0.1F, 35, 18, 8, 0);
    public static final Item RUM = registerDrink("rum", 1, 0.1F, 40, 20, 10, 0);
    public static final Item WHISKEY = registerDrink("whiskey", 1, 0.1F, 45, 22, 12, 0);
    public static final Item VODKA = registerDrink("vodka", 1, 0.1F, 50, 25, 15, 0);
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
        // Only include effects with a positive duration.
        List<MobEffectInstance> effects = new ArrayList<>();
        if (nauseaSeconds > 0) {
            effects.add(new MobEffectInstance(MobEffects.NAUSEA, nauseaSeconds * 20, 0));
        }
        if (slownessSeconds > 0) {
            effects.add(new MobEffectInstance(MobEffects.SLOWNESS, slownessSeconds * 20, slownessLevel));
        }
        if (weaknessSeconds > 0) {
            effects.add(new MobEffectInstance(MobEffects.WEAKNESS, weaknessSeconds * 20, 0));
        }
        Consumable consumable = Consumable.builder()
            .consumeSeconds(1.6F)
            .animation(ItemUseAnimation.DRINK)
            .sound(SoundEvents.GENERIC_DRINK)
            .onConsume(new ApplyStatusEffectsConsumeEffect(effects, 1.0F))
            .build();
        Item item = new Item(new Item.Properties().setId(key).food(food, consumable));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static Item registerEnergyDrink() {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "red_bull");
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties food = new FoodProperties.Builder()
            .nutrition(2)
            .saturationModifier(0.3F)
            .alwaysEdible()
            .build();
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
        FoodProperties food = new FoodProperties.Builder()
            .nutrition(nutrition)
            .saturationModifier(saturation)
            .build();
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
