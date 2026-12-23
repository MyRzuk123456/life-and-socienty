package dev.lifesociety;

import java.util.Random;

/** Косметические настройки. Размер 0..100 %, остальные — в указанных пределах. */
public record Look(int size, int separation, int lift, int depth, int rotation, int build, int stature, int waist) {
    public static Look defaults(boolean female) { return new Look(female ? 50 : 0, 0, 0, 0, 5, 1, 1, 0); }

    /** Постоянная «случайная» внешность NPC: одно и то же число даёт один и тот же результат. */
    public static Look random(long seed) {
        Random r = new Random(seed);
        return new Look(25 + r.nextInt(56), r.nextInt(5) - 2, r.nextInt(5) - 2, -r.nextInt(5), r.nextInt(11), 1, 1, 2 + r.nextInt(6));
    }

    public long pack() {
        long[] v = {size, separation + 10, lift + 10, depth + 10, rotation, build, stature, waist};
        long out = 0;
        for (int i = 0; i < v.length; i++) out |= v[i] << (7 * i);
        return out;
    }

    /** Значения вне пределов (например, от чужого клиента) обрезаются. */
    public static Look unpack(long c) {
        return new Look(field(c, 0, 0, 0, 100), field(c, 1, 10, -10, 10), field(c, 2, 10, -10, 10),
                field(c, 3, 10, -10, 10), field(c, 4, 0, 0, 30), field(c, 5, 0, 0, 2), field(c, 6, 0, 0, 2), field(c, 7, 0, 0, 10));
    }

    private static int field(long code, int index, int offset, int min, int max) {
        int value = (int) ((code >>> (7 * index)) & 127) - offset;
        return Math.max(min, Math.min(max, value));
    }
}
