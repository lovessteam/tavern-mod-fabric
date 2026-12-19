package ru.tavernmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class TavernClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("tavern", "controls")
    );
    private static final KeyMapping OPEN_MENU = KeyMappingHelper.registerKeyMapping(
        new KeyMapping(
            "key.tavern.open_menu",
            InputConstants.Type.KEYBOARD,
            InputConstants.KEY_O,
            CATEGORY
        )
    );

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(TavernMenuResponse.TYPE, (payload, context) ->
            context.client().execute(() -> {
                String data = payload.data();
                if (data.startsWith("OPEN;")) {
                    context.client().setScreen(new TavernScreen());
                    data = data.substring(5);
                }
                TavernScreen.receive(data);
            })
        );
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_MENU.consumeClick()) {
                if (client.player != null) {
                    client.gui.setScreen(new TavernScreen());
                    ClientPlayNetworking.send(new TavernMenuRequest("refresh"));
                }
            }
        });
    }
}
