package ru.tavernmod;

import net.fabricmc.api.ModInitializer;

public final class TavernMod implements ModInitializer {
    public static final String MOD_ID = "tavern";

    @Override
    public void onInitialize() {
        ModItems.initialize();
        TavernCommands.register();
    }
}
