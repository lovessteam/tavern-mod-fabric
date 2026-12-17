package ru.tavernmod;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.core.Registry;

public final class ModItems {
    public static final Item TAVERN_COIN = register("tavern_coin");
    public static final Item WOODEN_MUG = register("wooden_mug");
    public static final Item ALCOHOL_BOTTLE = register("alcohol_bottle");
    public static final Item GRAPES = register("grapes");
    public static final Item ALE = register("ale");
    public static final Item CIDER = register("cider");
    public static final Item MEAD = register("mead");
    public static final Item STOUT = register("stout");
    public static final Item LAGER = register("lager");
    public static final Item PORTER = register("porter");
    public static final Item RED_WINE = register("red_wine");
    public static final Item BERRY_WINE = register("berry_wine");
    public static final Item RUM = register("rum");
    public static final Item WHISKEY = register("whiskey");
    public static final Item VODKA = register("vodka");
    public static final Item CHERRY_LIQUEUR = register("cherry_liqueur");
    public static final Item JAGERMEISTER = register("jagermeister");
    public static final Item TAVERN_STEW = register("tavern_stew");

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
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
            entries.accept(TAVERN_COIN));
    }

    private static Item register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = new Item(new Item.Properties().setId(key));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }
}
