package ru.tavernmod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TavernMenuRequest(String action) implements CustomPacketPayload {
    public static final Type<TavernMenuRequest> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath("tavern", "menu_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TavernMenuRequest> CODEC =
        StreamCodec.composite(ByteBufCodecs.STRING_UTF8, TavernMenuRequest::action, TavernMenuRequest::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
