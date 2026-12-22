package dev.lifesociety.core;
import java.util.*;

/** Предложения, ждущие ответа игрока. NPC отвечает сразу по своим правилам. Живут до конца сеанса. */
public final class Proposals {
    public enum Result { ACCEPTED, REFUSED, WAITING }
    public record Proposal(UUID from, UUID to, Stage target) {}
    private final Society society;
    private final Map<Pair, Proposal> waiting = new HashMap<>();

    public Proposals(Society society) { this.society = society; }

    public Result propose(UUID from, UUID to, Stage target) {
        if (!society.canAdvance(from, to, target)) return Result.REFUSED;
        if (society.get(to).player()) {
            waiting.put(Pair.of(from, to), new Proposal(from, to, target));
            return Result.WAITING;
        }
        society.advance(from, to, target);
        return Result.ACCEPTED;
    }

    /** Ответить может только адресат. Условия проверяются заново: они могли измениться. */
    public Result answer(UUID responder, UUID from, boolean yes) {
        Proposal p = waiting.get(Pair.of(responder, from));
        if (p == null || !p.to().equals(responder)) return Result.REFUSED;
        waiting.remove(Pair.of(responder, from));
        return yes && society.advance(p.from(), p.to(), p.target()) ? Result.ACCEPTED : Result.REFUSED;
    }
}
