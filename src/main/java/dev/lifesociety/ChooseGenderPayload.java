package dev.lifesociety;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ChooseGenderPayload(boolean female) implements CustomPacketPayload {
    public static final Type<ChooseGenderPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("lifesociety", "choose_gender"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChooseGenderPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, ChooseGenderPayload::female, ChooseGenderPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
