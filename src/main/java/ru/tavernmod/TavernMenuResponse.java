package ru.tavernmod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record TavernMenuResponse(String data) implements CustomPacketPayload {
    public static final Type<TavernMenuResponse> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath("tavern", "menu_response"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TavernMenuResponse> CODEC =
        StreamCodec.composite(ByteBufCodecs.STRING_UTF8, TavernMenuResponse::data, TavernMenuResponse::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
