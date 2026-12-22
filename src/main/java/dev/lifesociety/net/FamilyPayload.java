package dev.lifesociety.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Семейное дерево: по строке на поколение. */
public record FamilyPayload(String tree) implements CustomPacketPayload {
    public static final Type<FamilyPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("lifesociety", "family"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FamilyPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, FamilyPayload::tree, FamilyPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
