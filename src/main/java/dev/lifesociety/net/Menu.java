package dev.lifesociety.net;

import dev.lifesociety.GenderData;
import dev.lifesociety.Look;
import dev.lifesociety.core.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.lifesociety.world.Resident;
import dev.lifesociety.world.World;
import java.util.Random;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

/** Серверная сторона меню: все проверки здесь, клиенту не доверяем. */
public final class Menu {
    private static final String[] STAGES = {"незнакомцы", "знакомые", "друзья", "симпатия", "пара", "супруги"};

    public static void init() {
        PayloadTypeRegistry.clientboundPlay().register(OpenMenuPayload.TYPE, OpenMenuPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ActionPayload.TYPE, ActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(LookPayload.TYPE, LookPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(FamilyPayload.TYPE, FamilyPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(LookPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            player.setAttached(GenderData.FEMALE, payload.female());
            player.setAttached(GenderData.LOOK, Look.unpack(payload.look()).pack());
            World.player(player);
        });
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            if (payload.code() == ActionPayload.FAMILY && payload.entityId() < 0) {
                family(player, World.player(player));
                return;
            }
            if (player.level().getEntity(payload.entityId()) instanceof Resident npc
                    && npc.isAlive() && player.distanceToSqr(npc) <= 64) {
                act(player, npc, payload.code());
            }
        });
    }

    private static void act(ServerPlayer player, Resident npc, int code) {
        Society s = World.society();
        Person me = World.player(player);
        Person them = s.find(npc.getUUID());
        if (them == null) return;
        String reply;
        if (code >= 0 && code < Action.values().length) {
            Action action = Action.values()[code];
            var held = player.getItemInHand(InteractionHand.MAIN_HAND);
            if (action == Action.GIFT && held.isEmpty()) {
                reply = "Возьми подарок в основную руку.";
            } else if (action == Action.WALK && s.stageBetween(me.id(), them.id()) == Stage.STRANGERS) {
                reply = "Сначала давай познакомимся.";
            } else {
                boolean counted = s.interact(me.id(), them.id(), action);
                if (counted && action == Action.GIFT && !player.hasInfiniteMaterials()) held.shrink(1);
                if (counted && action == Action.WALK) npc.walkWith(player);
                reply = Dialogue.reply(them, s.stageBetween(me.id(), them.id()), action, counted);
            }
        } else if (code == ActionPayload.ADVANCE) {
            int next = s.stageBetween(me.id(), them.id()).ordinal() + 1;
            boolean ok = next < Stage.values().length && s.advance(me.id(), them.id(), Stage.values()[next]);
            reply = ok ? "Да, я согласен на это." : "Пока рано или это невозможно.";
            if (ok && them.sex() == Sex.FEMALE) reply = "Да, я согласна.";
        } else if (code == ActionPayload.BREAK_UP) {
            reply = s.breakUp(me.id(), them.id()) ? "Жаль, что всё так вышло." : "Нам не с чем расставаться.";
        } else if (code == ActionPayload.CHILD) {
            var child = s.haveChild(me.id(), them.id(), World.childName(new Random()));
            child.ifPresent(c -> World.spawn((ServerLevel) player.level(), c, npc.blockPosition()));
            reply = child.isPresent() ? "У нас пополнение в семье!" : "Это возможно только в браке (до 3 детей).";
        } else if (code == ActionPayload.FAMILY) {
            family(player, them);
            return;
        } else if (code == ActionPayload.TRADE) {
            reply = trade(player, npc, them);
        } else if (code == ActionPayload.MOVE) {
            if (s.stageBetween(me.id(), them.id()) == Stage.SPOUSES || them.parentA() != null
                    && (them.parentA().equals(me.id()) || them.parentB().equals(me.id()))) {
                npc.setHomeTo(player.blockPosition(), 24);
                reply = "Теперь мой дом здесь.";
            } else {
                reply = "Переехать к тебе может только семья.";
            }
        } else {
            return;
        }
        World.save(context(player));
        open(player, npc, reply);
    }

    private static net.minecraft.server.MinecraftServer context(ServerPlayer player) {
        return ((ServerLevel) player.level()).getServer();
    }

    private static String trade(ServerPlayer player, Resident npc, Person them) {
        if (!them.adult(World.society().day())) return "Я ещё слишком мал для торговли.";
        Item goods = switch (them.profession()) {
            case "farmer" -> Items.BREAD; case "fisher" -> Items.COD; case "smith" -> Items.IRON_INGOT;
            case "builder" -> Items.OAK_PLANKS; case "trader" -> Items.APPLE; default -> null;
        };
        if (goods == null) return "Мне нечего продать.";
        var held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!held.is(Items.EMERALD)) return "Возьми изумруд в основную руку.";
        int count = switch (them.profession()) {
            case "smith" -> 1; case "builder" -> 8; default -> 3;
        } + npc.takeStock();
        if (!player.hasInfiniteMaterials()) held.shrink(1);
        ItemStack stack = new ItemStack(goods, count);
        if (!player.getInventory().add(stack)) player.spawnAtLocation((ServerLevel) player.level(), stack);
        return "Держи, всё свежее.";
    }

    private static void family(ServerPlayer player, Person p) {
        if (!ServerPlayNetworking.canSend(player, FamilyPayload.TYPE)) return;
        Society s = World.society();
        FamilyTree own = FamilyTree.of(s, p.id());
        var grand = own.parents().stream().flatMap(x -> FamilyTree.of(s, x.id()).parents().stream()).toList();
        var grandchildren = own.children().stream().flatMap(x -> s.children(x.id()).stream()).toList();
        String middle = p.firstName() + own.spouse().map(x -> "  ♥  " + x.firstName()).orElse("");
        String tree = "Дедушки и бабушки: " + names(grand) + "\nРодители: " + names(own.parents())
                + "\n" + middle + "\nДети: " + names(own.children()) + "\nВнуки: " + names(grandchildren);
        ServerPlayNetworking.send(player, new FamilyPayload(tree));
    }

    public static String describe(Society s, Person p) {
        FamilyTree family = FamilyTree.of(s, p.id());
        String job = switch (p.profession()) {
            case "farmer" -> "фермер"; case "smith" -> "кузнец"; case "trader" -> "торговец";
            case "builder" -> "строитель"; case "fisher" -> "рыбак"; case "guard" -> "охранник";
            case "traveler" -> "путешественник"; case "child" -> "ребёнок"; default -> p.profession();
        };
        String trait = switch (p.trait()) {
            case FRIENDLY -> "дружелюбный"; case SHY -> "застенчивый";
            case ROMANTIC -> "романтичный"; case PRACTICAL -> "практичный";
        };
        return p.firstName() + " " + p.lastName() + ", " + (p.sex() == Sex.FEMALE ? "жен." : "муж.")
                + ", " + p.age(s.day()) + " лет\n" + job + ", характер: " + trait
                + "\nСупруг(а): " + family.spouse().map(Person::firstName).orElse("нет")
                + "\nДети: " + names(family.children()) + "\nРодители: " + names(family.parents());
    }

    private static String names(java.util.List<Person> list) {
        return list.isEmpty() ? "нет" : list.stream().map(Person::firstName).collect(Collectors.joining(", "));
    }

    public static void open(ServerPlayer player, Resident npc, String reply) {
        Society s = World.society();
        Person me = World.player(player);
        Person them = s.find(npc.getUUID());
        if (them == null || !ServerPlayNetworking.canSend(player, OpenMenuPayload.TYPE)) return;
        Stage stage = s.stageBetween(me.id(), them.id());
        int next = stage == Stage.SPOUSES ? -1 : stage.ordinal() + 1;
        // Детям романтические ступени не предлагаются вовсе.
        if (next >= Stage.CRUSH.ordinal() && !them.adult(s.day())) next = -1;
        String info = describe(s, them) + "\nОтношения: " + STAGES[stage.ordinal()]
                + " (" + s.bond(me.id(), them.id()).points() + "/100)";
        ServerPlayNetworking.send(player, new OpenMenuPayload(npc.getId(), info, reply, next, stage.ordinal()));
    }
}
