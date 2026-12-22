package dev.lifesociety.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ActionPayload(int entityId, int code) implements CustomPacketPayload {
    public static final int ADVANCE = 100, BREAK_UP = 101, CHILD = 102, FAMILY = 103, TRADE = 104, MOVE = 105;
    public static final Type<ActionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("lifesociety", "action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ActionPayload::entityId,
            ByteBufCodecs.VAR_INT, ActionPayload::code,
            ActionPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
