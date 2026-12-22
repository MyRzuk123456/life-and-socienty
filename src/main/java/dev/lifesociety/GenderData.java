package dev.lifesociety;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;

/** Пол игрока: true — женский. Нет значения — игрок ещё не выбирал. */
public final class GenderData {
    public static final AttachmentType<Boolean> FEMALE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath("lifesociety", "female"),
            builder -> builder
                    .persistent(Codec.BOOL)
                    .copyOnDeath()
                    .syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

    public static final AttachmentType<Integer> LOOK = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath("lifesociety", "look"),
            builder -> builder
                    .persistent(Codec.INT)
                    .copyOnDeath()
                    .syncWith(ByteBufCodecs.INT, AttachmentSyncPredicate.all()));

    /** Обращение к методу гарантирует регистрацию при запуске. */
    public static void init() {}
}
