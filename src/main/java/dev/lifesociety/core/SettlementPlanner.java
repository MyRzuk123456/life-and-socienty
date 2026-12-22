package dev.lifesociety.core;
import java.util.*;

/** Строит план поселения и заселяет его. Блоки в мир не ставит: это задача слоя Minecraft. */
public final class SettlementPlanner {
    public enum Kind { CAMP, VILLAGE, CITY }
    public enum Building { TENT, CAMPFIRE, STORAGE, HOUSE, FARM, WELL, MARKET, SHOP, TOWN_HALL, GUARD_POST, SQUARE }
    /** x, z — смещение центра участка от центра поселения в блоках. */
    public record Plot(Building building, int x, int z, List<UUID> residents) {}
    public record Settlement(Kind kind, List<Plot> plots) {
        public List<UUID> residents() { return plots.stream().flatMap(p -> p.residents().stream()).toList(); }
    }
    public static final int SPACING = 14;

    private static final String[] MALE = {"Пётр", "Олег", "Иван", "Мирон", "Лев", "Артём", "Глеб", "Савва"};
    private static final String[] FEMALE = {"Анна", "Мила", "Вера", "Дарья", "Яна", "Злата", "Нина", "Ольга"};
    private static final String[] SURNAMES = {"Лесн", "Речн", "Горн", "Полев", "Каменн", "Заречн", "Лугов", "Дубров"};
    private static final String[] JOBS = {"farmer", "smith", "trader", "builder", "fisher", "guard"};

    public static Settlement plan(Society society, Kind kind, long seed) {
        Random r = new Random(seed);
        List<Building> list = new ArrayList<>();
        switch (kind) {
            case CAMP -> { list.add(Building.CAMPFIRE); add(list, Building.STORAGE, 1); add(list, Building.TENT, 3 + r.nextInt(3)); }
            case VILLAGE -> { list.add(Building.WELL); add(list, Building.MARKET, 1); add(list, Building.FARM, 3); add(list, Building.HOUSE, 6 + r.nextInt(4)); }
            case CITY -> {
                list.add(Building.SQUARE); add(list, Building.TOWN_HALL, 1); add(list, Building.MARKET, 3);
                add(list, Building.SHOP, 6); add(list, Building.GUARD_POST, 4); add(list, Building.HOUSE, 20 + r.nextInt(8));
            }
        }
        List<int[]> cells = cells(list.size());
        // Первый участок (костёр, колодец, площадь) остаётся в центре, остальные перемешиваются.
        Collections.shuffle(cells.subList(1, cells.size()), r);
        List<Plot> plots = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Building b = list.get(i);
            List<UUID> residents = switch (b) {
                case HOUSE -> family(society, r);
                case TENT -> List.of(single(society, r, new String[] {"trader", "guard", "traveler"}[i % 3]));
                default -> List.of();
            };
            plots.add(new Plot(b, cells.get(i)[0] * SPACING, cells.get(i)[1] * SPACING, residents));
        }
        return new Settlement(kind, plots);
    }

    private static void add(List<Building> list, Building b, int n) { for (int i = 0; i < n; i++) list.add(b); }

    /** Клетки квадратными кольцами от центра. */
    private static List<int[]> cells(int count) {
        List<int[]> out = new ArrayList<>();
        out.add(new int[] {0, 0});
        for (int ring = 1; out.size() < count; ring++)
            for (int x = -ring; x <= ring; x++)
                for (int z = -ring; z <= ring; z++)
                    if (Math.max(Math.abs(x), Math.abs(z)) == ring) out.add(new int[] {x, z});
        return new ArrayList<>(out.subList(0, count));
    }

    private static UUID single(Society s, Random r, String job) {
        boolean female = r.nextBoolean();
        String[] names = female ? FEMALE : MALE;
        return s.add(names[r.nextInt(names.length)], SURNAMES[r.nextInt(SURNAMES.length)] + (female ? "ая" : "ой"),
                female ? Sex.FEMALE : Sex.MALE, 18 + r.nextInt(35), job,
                Trait.values()[r.nextInt(Trait.values().length)], false).id();
    }

    private static List<UUID> family(Society s, Random r) {
        String stem = SURNAMES[r.nextInt(SURNAMES.length)];
        UUID wife = s.add(FEMALE[r.nextInt(FEMALE.length)], stem + "ая", Sex.FEMALE, 24 + r.nextInt(20),
                JOBS[r.nextInt(JOBS.length)], Trait.values()[r.nextInt(4)], false).id();
        UUID husband = s.add(MALE[r.nextInt(MALE.length)], stem + "ой", Sex.MALE, 24 + r.nextInt(20),
                JOBS[r.nextInt(JOBS.length)], Trait.values()[r.nextInt(4)], false).id();
        Bond bond = s.bond(wife, husband);
        bond.points = 90;
        bond.stage = Stage.SPOUSES;
        List<UUID> out = new ArrayList<>(List.of(wife, husband));
        for (int n = r.nextInt(3); n > 0; n--) {
            long birth = s.day() - (long) (1 + r.nextInt(5)) * Person.DAYS_PER_YEAR;
            Person child = s.createChild(wife, husband, "?", birth);
            String name = (child.sex() == Sex.FEMALE ? FEMALE : MALE)[r.nextInt(8)];
            s.rename(child.id(), name, stem + (child.sex() == Sex.FEMALE ? "ая" : "ой"));
            out.add(child.id());
        }
        return out;
    }
}
