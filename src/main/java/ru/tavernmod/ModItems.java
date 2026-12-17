package ru.tavernmod;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.Registry;

public final class ModItems {
    public static final Item TAVERN_COIN = register("tavern_coin");
    public static final Item WOODEN_MUG = register("wooden_mug");
    public static final Item ALCOHOL_BOTTLE = register("alcohol_bottle");
    public static final Item GRAPES = registerFood("grapes", 2, 0.3F, false);
    public static final Item ALE = registerFood("ale", 1, 0.2F, true);
    public static final Item CIDER = registerFood("cider", 2, 0.3F, true);
    public static final Item MEAD = registerFood("mead", 2, 0.4F, true);
    public static final Item STOUT = registerFood("stout", 2, 0.4F, true);
    public static final Item LAGER = registerFood("lager", 2, 0.3F, true);
    public static final Item PORTER = registerFood("porter", 2, 0.4F, true);
    public static final Item RED_WINE = registerFood("red_wine", 1, 0.2F, true);
    public static final Item BERRY_WINE = registerFood("berry_wine", 2, 0.3F, true);
    public static final Item RUM = registerFood("rum", 1, 0.1F, true);
    public static final Item WHISKEY = registerFood("whiskey", 1, 0.1F, true);
    public static final Item VODKA = registerFood("vodka", 1, 0.1F, true);
    public static final Item CHERRY_LIQUEUR = registerFood("cherry_liqueur", 2, 0.2F, true);
    public static final Item JAGERMEISTER = registerFood("jagermeister", 1, 0.1F, true);
    public static final Item TAVERN_STEW = registerFood("tavern_stew", 8, 0.8F, false);
    public static final Item MEAT_PIE = registerFood("meat_pie", 7, 0.7F, false);
    public static final Item BERRY_TART = registerFood("berry_tart", 6, 0.6F, false);
    public static final Item HONEY_BREAD = registerFood("honey_bread", 5, 0.6F, false);

    private ModItems() {
    }

    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
            entries.accept(WOODEN_MUG);
            entries.accept(ALCOHOL_BOTTLE);
            entries.accept(GRAPES);
            entries.accept(ALE);
            entries.accept(CIDER);
            entries.accept(MEAD);
            entries.accept(STOUT);
            entries.accept(LAGER);
            entries.accept(PORTER);
            entries.accept(RED_WINE);
            entries.accept(BERRY_WINE);
            entries.accept(RUM);
            entries.accept(WHISKEY);
            entries.accept(VODKA);
            entries.accept(CHERRY_LIQUEUR);
            entries.accept(JAGERMEISTER);
            entries.accept(TAVERN_STEW);
            entries.accept(MEAT_PIE);
            entries.accept(BERRY_TART);
            entries.accept(HONEY_BREAD);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
            entries.accept(TAVERN_COIN));
    }

    private static Item registerFood(String path, int nutrition, float saturation, boolean alwaysEdible) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        FoodProperties.Builder food = new FoodProperties.Builder()
            .nutrition(nutrition)
            .saturationModifier(saturation);
        if (alwaysEdible) food.alwaysEdible();
        Item item = new Item(new Item.Properties().setId(key).food(food.build()));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    private static Item register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = new Item(new Item.Properties().setId(key));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }
}
