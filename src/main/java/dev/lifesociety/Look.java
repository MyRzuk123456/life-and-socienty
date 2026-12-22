package dev.lifesociety;

/** Косметические настройки одним числом: грудь 0..3, телосложение 0..2, рост 0..2. */
public record Look(int chest, int build, int height) {
    public static Look defaults(boolean female) { return new Look(female ? 2 : 0, 1, 1); }
    public int pack() { return chest + 10 * build + 100 * height; }
    public static Look unpack(int code) {
        return new Look(clamp(code % 10, 3), clamp(code / 10 % 10, 2), clamp(code / 100, 2));
    }
    private static int clamp(int v, int max) { return Math.max(0, Math.min(max, v)); }
}
