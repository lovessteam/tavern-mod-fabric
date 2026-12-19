package ru.tavernmod;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class TavernSounds {
    public static final SoundEvent VISITOR_SIP = register("visitor_sip");
    public static final SoundEvent VISITOR_EAT = register("visitor_eat");
    public static final SoundEvent BARREL_OPEN = register("barrel_open");
    public static final SoundEvent BARREL_BUBBLE = register("barrel_bubble");
    public static final SoundEvent BARREL_POUR = register("barrel_pour");
    public static final SoundEvent HOOKAH_BUBBLE = register("hookah_bubble");

    private TavernSounds() {}

    private static SoundEvent register(String path) {
        Identifier id = Identifier.fromNamespaceAndPath(TavernMod.MOD_ID, path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void initialize() {
        // Referencing the sound fields registers all custom sound events.
    }
}
