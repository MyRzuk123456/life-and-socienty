package dev.lifesociety.core;
public enum Action {
    GREET(1), TALK(3), INTRODUCE(2), COMPLIMENT(3), GIFT(6), WALK(5);
    final int points;
    Action(int points) { this.points = points; }
}
