package dev.lifesociety.core;
import java.util.*;

/** Все правила отношений и семьи. Не зависит от Minecraft. Не потокобезопасен: вызывать из серверного потока. */
public final class Society {
    static final int MAX_CHILDREN = 3;
    final Map<UUID, Person> people = new LinkedHashMap<>();
    final Map<Pair, Bond> bonds = new LinkedHashMap<>();
    long day;
    private final Random random;

    public Society(long seed) { random = new Random(seed); }
    public long day() { return day; }
    /** Только для нового общества: отсчёт начинается с текущего дня мира. */
    public void startAt(long worldDay) { if (people.isEmpty()) day = worldDay; }
    public Collection<Person> people() { return Collections.unmodifiableCollection(people.values()); }
    public Person get(UUID id) { return Objects.requireNonNull(people.get(id), "Неизвестный персонаж"); }
    public Bond bond(UUID x, UUID y) { return bonds.computeIfAbsent(Pair.of(x, y), k -> new Bond()); }

    public Person add(String first, String last, Sex sex, int age, String job, Trait trait, boolean player) {
        Person p = new Person(UUID.randomUUID(), first, last, sex, day - (long) age * Person.DAYS_PER_YEAR,
                job, trait, player, null, null, random.nextInt(6), random.nextInt(6));
        people.put(p.id(), p);
        return p;
    }

    public void rename(UUID id, String first, String last) {
        Person p = get(id);
        people.put(id, new Person(id, first, last, p.sex(), p.birthDay(), p.profession(), p.trait(),
                p.player(), p.parentA(), p.parentB(), p.skinTone(), p.hairColor()));
    }

    public Stage stageBetween(UUID x, UUID y) {
        Bond b = bonds.get(Pair.of(x, y));
        return b == null ? Stage.STRANGERS : b.stage;
    }

    /** Регистрирует игрока под его настоящим UUID. */
    public Person ensurePlayer(UUID id, String name, Sex sex) {
        Person old = people.get(id);
        Person p = new Person(id, name, "", sex, old != null ? old.birthDay() : day - 25L * Person.DAYS_PER_YEAR,
                "player", Trait.FRIENDLY, true, null, null, 0, 0);
        people.put(id, p);
        return p;
    }

    public Person find(UUID id) { return people.get(id); }
    public boolean dead(UUID id) { return "dead".equals(get(id).profession()); }

    /** Умерший остаётся в семейном дереве, а его партнёр снова свободен. */
    public void die(UUID id) {
        Person p = get(id);
        people.put(id, new Person(id, p.firstName(), p.lastName(), p.sex(), p.birthDay(), "dead", p.trait(),
                false, p.parentA(), p.parentB(), p.skinTone(), p.hairColor()));
        bonds.forEach((k, b) -> {
            if ((k.a().equals(id) || k.b().equals(id)) && b.stage.ordinal() >= Stage.CRUSH.ordinal())
                b.stage = Stage.FRIENDS;
        });
    }

    /** Каждое действие засчитывается не чаще раза в игровой день. */
    public boolean interact(UUID from, UUID to, Action action) {
        Bond b = bond(from, to);
        Long last = b.lastDone.get(action);
        if (last != null && last == day) return false;
        b.lastDone.put(action, day);
        int bonus = get(to).trait().favourite == action ? 2 : 0;
        b.points = Math.min(100, b.points + action.points + bonus);
        if (b.stage == Stage.STRANGERS && (action == Action.INTRODUCE || b.points >= 8)) b.stage = Stage.ACQUAINTANCES;
        return true;
    }

    /** Можно ли перейти на следующую ступень. Переход только по одной ступени. */
    public boolean canAdvance(UUID x, UUID y, Stage target) {
        Bond b = bond(x, y);
        if (target.ordinal() != b.stage.ordinal() + 1) return false;
        int needed = switch (target) {
            case STRANGERS, ACQUAINTANCES -> 0;
            case FRIENDS -> 25;
            case CRUSH -> 45;
            case COUPLE -> 60;
            case SPOUSES -> 85;
        };
        if (b.points < needed) return false;
        if (target.ordinal() < Stage.CRUSH.ordinal()) return true;
        return get(x).adult(day) && get(y).adult(day) && !closeKin(x, y) && !taken(x, y) && !taken(y, x);
    }

    /** Вызывать только после согласия обоих: для игрока это нажатие «Принять». */
    public boolean advance(UUID x, UUID y, Stage target) {
        if (!canAdvance(x, y, target)) return false;
        bond(x, y).stage = target;
        return true;
    }

    public boolean breakUp(UUID x, UUID y) {
        Bond b = bond(x, y);
        if (b.stage.ordinal() < Stage.CRUSH.ordinal()) return false;
        b.stage = Stage.ACQUAINTANCES;
        b.points = 15;
        return true;
    }

    private boolean taken(UUID who, UUID except) {
        return bonds.entrySet().stream().anyMatch(e -> {
            Pair k = e.getKey();
            if (e.getValue().stage.ordinal() < Stage.COUPLE.ordinal()) return false;
            return (k.a().equals(who) && !k.b().equals(except)) || (k.b().equals(who) && !k.a().equals(except));
        });
    }

    /** Родственники: предок/потомок или есть общий предок в пределах трёх поколений. */
    public boolean closeKin(UUID x, UUID y) {
        Set<UUID> a = lineage(x, 3), b = lineage(y, 3);
        a.retainAll(b);
        return !a.isEmpty();
    }

    private Set<UUID> lineage(UUID id, int depth) {
        Set<UUID> out = new HashSet<>();
        out.add(id);
        Person p = people.get(id);
        if (p != null && depth > 0) {
            if (p.parentA() != null) out.addAll(lineage(p.parentA(), depth - 1));
            if (p.parentB() != null) out.addAll(lineage(p.parentB(), depth - 1));
        }
        return out;
    }

    public List<Person> children(UUID parent) {
        return people.values().stream()
                .filter(p -> parent.equals(p.parentA()) || parent.equals(p.parentB())).toList();
    }

    /** Ребёнок возможен только у взрослых супругов. Согласие игроков проверяет вызывающий код. */
    public Optional<Person> haveChild(UUID x, UUID y, String firstName) {
        if (bond(x, y).stage != Stage.SPOUSES || children(x).size() >= MAX_CHILDREN
                || children(y).size() >= MAX_CHILDREN) return Optional.empty();
        return Optional.of(createChild(x, y, firstName, day));
    }

    Person createChild(UUID x, UUID y, String firstName, long birthDay) {
        Person a = get(x), b = get(y);
        Person child = new Person(UUID.randomUUID(), firstName, a.lastName(),
                random.nextBoolean() ? Sex.MALE : Sex.FEMALE, birthDay, "child",
                Trait.values()[random.nextInt(Trait.values().length)], false, x, y,
                random.nextBoolean() ? a.skinTone() : b.skinTone(),
                random.nextBoolean() ? a.hairColor() : b.hairColor());
        people.put(child.id(), child);
        return child;
    }

    /**
     * Упрощённая симуляция на один день для далёких NPC. Игроков не трогает вовсе.
     * group — жители одного поселения; стоимость линейна по числу жителей (плюс проверка пар).
     */
    public void simulateDay(List<UUID> group) {
        List<UUID> npcs = new ArrayList<>(group.stream().filter(id -> !get(id).player()).toList());
        Collections.shuffle(npcs, random);
        for (int i = 0; i + 1 < npcs.size(); i += 2) {
            UUID x = npcs.get(i), y = npcs.get(i + 1);
            interact(x, y, Action.values()[random.nextInt(Action.values().length)]);
            Stage next = Stage.values()[Math.min(bond(x, y).stage.ordinal() + 1, Stage.SPOUSES.ordinal())];
            if (random.nextInt(4) == 0) advance(x, y, next);
        }
    }

    public void nextDay() { day++; }
}
