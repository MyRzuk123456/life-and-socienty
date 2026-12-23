package dev.lifesociety.client;

import dev.lifesociety.GenderData;
import dev.lifesociety.Look;
import net.minecraft.client.Minecraft;

/** Настройки игрока по номеру сущности из состояния отрисовки. */
public final class Looks {
    public static Look of(int entityId) {
        var level = Minecraft.getInstance().level;
        var entity = level == null ? null : level.getEntity(entityId);
        if (entity == null) return Look.defaults(false);
        Long code = entity.getAttached(GenderData.LOOK);
        boolean female = Boolean.TRUE.equals(entity.getAttached(GenderData.FEMALE));
        if (code == null) return Look.defaults(female);
        Look look = Look.unpack(code);
        return female ? look : new Look(0, 0, 0, 0, 0, look.build(), look.stature(), 0);
    }
}
