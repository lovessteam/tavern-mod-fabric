package ru.tavernmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public final class TavernMod implements ModInitializer {
    public static final String MOD_ID = "tavern";

    @Override
    public void onInitialize() {
        ModItems.initialize();
        TavernBlocks.initialize();
        TavernCreativeTabs.initialize();
        TavernSounds.initialize();
        TavernMenuNetworking.register();
        TavernCommands.register();
        TavernVisitors.register();
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            TavernEconomy.load(server);
            TavernBlocks.loadFermentation(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            TavernBlocks.saveFermentation(server);
            TavernEconomy.save(server);
        });
    }
}
