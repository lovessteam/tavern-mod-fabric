package ru.tavernmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public final class TavernMod implements ModInitializer {
    public static final String MOD_ID = "tavern";

    @Override
    public void onInitialize() {
        ModItems.initialize();
        TavernBlocks.initialize();
        TavernSounds.initialize();
        TavernCommands.register();
        TavernVisitors.register();
        ServerLifecycleEvents.SERVER_STARTED.register(TavernEconomy::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(TavernEconomy::save);
    }
}
