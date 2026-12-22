package ru.tavernmod;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class TavernCreativeTabs {
    private static final ResourceKey<CreativeModeTab> TAVERN_TAB_KEY =
        ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, "tavern"));

    private TavernCreativeTabs() {
    }

    public static void initialize() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAVERN_TAB_KEY,
            FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.tavern.tavern"))
                .icon(() -> new ItemStack(ModItems.WOODEN_MUG))
                .displayItems((parameters, output) -> {
                    output.accept(ModItems.TAVERN_COIN);
                    output.accept(ModItems.WOODEN_MUG);
                    output.accept(ModItems.ALCOHOL_BOTTLE);
                    output.accept(ModItems.GRAPES);
                    output.accept(ModItems.MAGIC_SALT);
                    output.accept(ModItems.HERB_LEAF);
                    output.accept(ModItems.JOINT);
                    output.accept(ModItems.LSD);
                    output.accept(ModItems.DOUBLE_CUP);
                    output.accept(ModItems.CODEINE);
                    output.accept(ModItems.SPRITE);
                    output.accept(ModItems.LEAN);
                    output.accept(ModItems.ALE);
                    output.accept(ModItems.CIDER);
                    output.accept(ModItems.MEAD);
                    output.accept(ModItems.STOUT);
                    output.accept(ModItems.LAGER);
                    output.accept(ModItems.PORTER);
                    output.accept(ModItems.RED_WINE);
                    output.accept(ModItems.BERRY_WINE);
                    output.accept(ModItems.RUM);
                    output.accept(ModItems.WHISKEY);
                    output.accept(ModItems.VODKA);
                    output.accept(ModItems.CHERRY_LIQUEUR);
                    output.accept(ModItems.JAGERMEISTER);
                    output.accept(ModItems.RED_BULL);
                    output.accept(ModItems.TAVERN_STEW);
                    output.accept(ModItems.MEAT_PIE);
                    output.accept(ModItems.BERRY_TART);
                    output.accept(ModItems.HONEY_BREAD);
                    output.accept(TavernBlocks.FERMENTING_BARREL);
                    output.accept(TavernBlocks.GRAPE_BUSH);
                    output.accept(TavernBlocks.HERB_PLANT);
                    output.accept(TavernBlocks.TAVERN_TABLE);
                    output.accept(TavernBlocks.TAVERN_CHAIR);
                    output.accept(TavernBlocks.BAR_COUNTER);
                    output.accept(TavernBlocks.BOTTLE_SHELF);
                    output.accept(TavernBlocks.WINE_RACK);
                    output.accept(TavernBlocks.HOOKAH);
                })
                .build());
    }
}
