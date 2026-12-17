package ru.tavernmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class TavernClient implements ClientModInitializer {
    private static final KeyMapping OPEN_MENU = KeyBindingHelper.registerKeyBinding(
        new KeyMapping(
            "key.tavern.open_menu",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            "category.tavern.controls"
        )
    );

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_MENU.consumeClick()) {
                if (client.player != null) {
                    client.setScreen(new TavernScreen());
                }
            }
        });
    }
}
