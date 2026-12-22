package dev.lifesociety.core;

/** Короткие ответы NPC. Зависят от ступени отношений, характера и пола говорящего. */
public final class Dialogue {
    public static String reply(Person npc, Stage stage, Action action, boolean counted) {
        boolean f = npc.sex() == Sex.FEMALE;
        if (!counted) return "Мы сегодня это уже делали. Давай в другой раз.";
        if (action == npc.trait().favourite) return f ? "Как же я это люблю! Спасибо." : "Вот это по мне! Спасибо.";
        if (stage == Stage.STRANGERS)
            return npc.trait() == Trait.SHY ? "Э-э... здравствуй." : "Здравствуй! Мы, кажется, не знакомы.";
        if (stage.ordinal() >= Stage.COUPLE.ordinal()) return f ? "Я так рада тебя видеть." : "Я так рад тебя видеть.";
        if (stage == Stage.FRIENDS || stage == Stage.CRUSH) return "Хорошо, что заглянул к нам!";
        return "Приятно снова встретиться.";
    }
}
