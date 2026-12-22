package dev.lifesociety.core;
import java.util.*;

/** Ближайшая семья персонажа для меню «Семья». */
public record FamilyTree(List<Person> parents, Optional<Person> spouse, List<Person> children) {
    public static FamilyTree of(Society s, UUID id) {
        Person p = s.get(id);
        List<Person> parents = new ArrayList<>();
        if (p.parentA() != null) parents.add(s.get(p.parentA()));
        if (p.parentB() != null) parents.add(s.get(p.parentB()));
        Optional<Person> spouse = s.people().stream()
                .filter(o -> !o.id().equals(id) && s.stageBetween(id, o.id()) == Stage.SPOUSES).findFirst();
        return new FamilyTree(parents, spouse, s.children(id));
    }
}
