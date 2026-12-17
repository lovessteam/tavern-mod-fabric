package ru.tavernmod;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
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
    public static final Item ALE = register("ale");
    public static final Item CIDER = register("cider");
    public static final Item MEAD = register("mead");
    public static final Item TAVERN_STEW = register("tavern_stew");

    private ModItems() {
    }

    public static void initialize() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
            entries.accept(WOODEN_MUG);
            entries.accept(ALE);
            entries.accept(CIDER);
            entries.accept(MEAD);
            entries.accept(TAVERN_STEW);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries ->
            entries.accept(TAVERN_COIN));
    }

    private static Item register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = new Item(new Item.Properties().setId(key));
        return Registry.register(BuiltInRegistries.ITEM, id, item);
    }
}
