package dev.lifesociety.core;
import java.util.UUID;
/** Неупорядоченная пара: (a,b) и (b,a) дают один ключ. */
public record Pair(UUID a, UUID b) {
    public static Pair of(UUID x, UUID y) {
        if (x.equals(y)) throw new IllegalArgumentException("Нужны два разных персонажа");
        return x.compareTo(y) < 0 ? new Pair(x, y) : new Pair(y, x);
    }
}
