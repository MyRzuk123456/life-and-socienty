import dev.lifesociety.core.*;
import java.nio.file.*;
import java.util.*;

public class CoreTest {
    static int passed;
    static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
        passed++;
    }
    static void court(Society s, Person a, Person b, Stage until) {
        for (int i = 0; i < 100 && s.bond(a.id(), b.id()).stage() != until; i++) {
            for (Action x : Action.values()) s.interact(a.id(), b.id(), x);
            s.advance(a.id(), b.id(), Stage.values()[s.bond(a.id(), b.id()).stage().ordinal() + 1]);
            s.nextDay();
        }
    }
    public static void main(String[] args) throws Exception {
        Society s = new Society(1);
        Person a = s.add("Анна", "Лесная", Sex.FEMALE, 25, "farmer", Trait.SHY, false);
        Person b = s.add("Пётр", "Речной", Sex.MALE, 27, "smith", Trait.FRIENDLY, false);
        Person c = s.add("Игрок", "", Sex.MALE, 25, "player", Trait.FRIENDLY, true);
        check(s.interact(a.id(), b.id(), Action.GIFT), "подарок засчитан");
        check(!s.interact(a.id(), b.id(), Action.GIFT), "повтор в тот же день не засчитан");
        check(!s.advance(a.id(), b.id(), Stage.SPOUSES), "нельзя перескочить ступени");
        court(s, a, b, Stage.SPOUSES);
        check(s.bond(a.id(), b.id()).stage() == Stage.SPOUSES, "брак");
        court(s, a, c, Stage.SPOUSES);
        check(s.bond(a.id(), c.id()).stage().ordinal() < Stage.COUPLE.ordinal(), "нет второй пары");

        Person k1 = s.haveChild(a.id(), b.id(), "Мила").orElseThrow();
        Person k2 = s.haveChild(a.id(), b.id(), "Олег").orElseThrow();
        check(s.children(a.id()).size() == 2, "дети видны у родителя");
        check(s.closeKin(k1.id(), k2.id()) && s.closeKin(a.id(), k1.id()), "родство");
        Person adult = s.add("Иван", "Горный", Sex.MALE, 30, "guard", Trait.ROMANTIC, false);
        court(s, adult, k1, Stage.SPOUSES);
        check(s.bond(adult.id(), k1.id()).stage().ordinal() <= Stage.FRIENDS.ordinal(), "с детьми романтики нет");
        for (int i = 0; i < 18 * Person.DAYS_PER_YEAR; i++) s.nextDay();
        check(k1.adult(s.day()), "ребёнок вырос");
        court(s, k1, k2, Stage.SPOUSES);
        check(s.bond(k1.id(), k2.id()).stage() == Stage.FRIENDS, "родные не становятся парой");

        List<UUID> town = new ArrayList<>(List.of(c.id()));
        for (int i = 0; i < 200; i++)
            town.add(s.add("N" + i, "T", i % 2 == 0 ? Sex.MALE : Sex.FEMALE, 20, "x", Trait.PRACTICAL, false).id());
        int before = s.bond(c.id(), town.get(1)).points();
        for (int i = 0; i < 100; i++) { s.simulateDay(town); s.nextDay(); }
        check(s.bond(c.id(), town.get(1)).points() == before, "симуляция не трогает игроков");

        Path f = Files.createTempFile("society", ".dat");
        SaveCodec.save(s, f);
        Society t = SaveCodec.load(f, 1);
        check(t.day() == s.day(), "день сохранён");
        check(new ArrayList<>(t.people()).equals(new ArrayList<>(s.people())), "персонажи сохранены");
        check(t.bond(a.id(), b.id()).stage() == Stage.SPOUSES, "брак сохранён");
        check(s.breakUp(a.id(), b.id()), "расставание");
        check(Routine.at(2000, true) == Routine.WORK && Routine.at(2000, false) == Routine.PLAY
                && Routine.at(18000, true) == Routine.SLEEP, "распорядок");
        for (SettlementPlanner.Kind kind : SettlementPlanner.Kind.values()) {
            for (int seed = 0; seed < 50; seed++) {
                Society w = new Society(seed);
                var plan = SettlementPlanner.plan(w, kind, seed);
                check(plan.plots().stream().map(p -> p.x() + ":" + p.z()).distinct().count() == plan.plots().size(), "участки не пересекаются");
                check(plan.residents().size() == w.people().size() && !w.people().isEmpty(), "у каждого есть жильё");
                for (Person p : w.people()) {
                    check(!p.firstName().equals("?"), "имя задано");
                    if (p.parentA() != null) check(!p.adult(w.day()) && w.closeKin(p.id(), p.parentA()), "дети в семьях");
                }
            }
        }
        Society q = new Society(5);
        Person npc = q.add("Вера", "Луговая", Sex.FEMALE, 22, "farmer", Trait.FRIENDLY, false);
        Person me = q.add("Игрок", "", Sex.MALE, 22, "player", Trait.SHY, true);
        Proposals offers = new Proposals(q);
        check(offers.propose(npc.id(), me.id(), Stage.ACQUAINTANCES) == Proposals.Result.WAITING, "ждём игрока");
        check(q.stageBetween(npc.id(), me.id()) == Stage.STRANGERS, "без согласия ничего не меняется");
        check(offers.answer(npc.id(), me.id(), true) == Proposals.Result.REFUSED, "отправитель не отвечает за игрока");
        check(offers.answer(me.id(), npc.id(), true) == Proposals.Result.ACCEPTED, "игрок согласился");
        check(!Dialogue.reply(npc, Stage.FRIENDS, Action.TALK, true).isEmpty(), "ответ есть");
        check(FamilyTree.of(s, k2.id()).parents().size() == 2, "родители в дереве");
        System.out.println("OK: " + passed);
    }
}
