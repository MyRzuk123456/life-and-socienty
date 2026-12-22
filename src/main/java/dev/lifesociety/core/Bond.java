package dev.lifesociety.core;
import java.util.*;
public final class Bond {
    int points;
    Stage stage = Stage.STRANGERS;
    final Map<Action, Long> lastDone = new EnumMap<>(Action.class);
    public int points() { return points; }
    public Stage stage() { return stage; }
}
