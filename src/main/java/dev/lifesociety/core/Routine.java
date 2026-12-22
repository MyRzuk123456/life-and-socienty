package dev.lifesociety.core;
/** Распорядок по времени суток Minecraft (0 = 6:00, сутки = 24000 тиков). */
public enum Routine {
    SLEEP, WAKE, WORK, PLAY, SOCIALIZE, GO_HOME;
    public static Routine at(long worldTime, boolean adult) {
        long t = Math.floorMod(worldTime, 24000L);
        if (t < 1000) return WAKE;
        if (t < 9000) return adult ? WORK : PLAY;
        if (t < 11500) return adult ? SOCIALIZE : PLAY;
        if (t < 13000) return GO_HOME;
        return SLEEP;
    }
}
