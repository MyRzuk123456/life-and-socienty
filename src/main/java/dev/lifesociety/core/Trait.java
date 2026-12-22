package dev.lifesociety.core;
public enum Trait {
    FRIENDLY(Action.TALK), SHY(Action.WALK), ROMANTIC(Action.COMPLIMENT), PRACTICAL(Action.GIFT);
    final Action favourite;
    Trait(Action favourite) { this.favourite = favourite; }
}
