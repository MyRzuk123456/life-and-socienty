package dev.lifesociety.core;
import java.util.UUID;
/** parentA/parentB равны null у тех, чьи родители неизвестны. */
public record Person(UUID id, String firstName, String lastName, Sex sex, long birthDay,
                     String profession, Trait trait, boolean player, UUID parentA, UUID parentB,
                     int skinTone, int hairColor) {
    public static final int DAYS_PER_YEAR = 8;
    public static final int ADULT_AGE = 18;
    public int age(long day) { return (int) ((day - birthDay) / DAYS_PER_YEAR); }
    public boolean adult(long day) { return age(day) >= ADULT_AGE; }
}
