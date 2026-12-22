package dev.lifesociety.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** info и reply — строки для показа; next — номер следующей ступени или -1. */
public record OpenMenuPayload(int entityId, String info, String reply, int next, int stage)
        implements CustomPacketPayload {
    public static final Type<OpenMenuPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("lifesociety", "open_menu"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenMenuPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenMenuPayload::entityId,
            ByteBufCodecs.STRING_UTF8, OpenMenuPayload::info,
            ByteBufCodecs.STRING_UTF8, OpenMenuPayload::reply,
            ByteBufCodecs.INT, OpenMenuPayload::next,
            ByteBufCodecs.INT, OpenMenuPayload::stage,
            OpenMenuPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
