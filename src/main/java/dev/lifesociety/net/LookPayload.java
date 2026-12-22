package dev.lifesociety.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record LookPayload(boolean female, int look) implements CustomPacketPayload {
    public static final Type<LookPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("lifesociety", "look"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LookPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, LookPayload::female, ByteBufCodecs.VAR_INT, LookPayload::look, LookPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
