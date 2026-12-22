package dev.lifesociety.world;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.lifesociety.GenderData;
import dev.lifesociety.core.*;
import dev.lifesociety.net.Menu;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class LifeCommands {
    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> gender = Commands.literal("gender");
            for (String value : new String[] {"male", "female"}) {
                gender.then(Commands.literal(value).executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    player.setAttached(GenderData.FEMALE, value.equals("female"));
                    World.player(player);
                    reply(ctx.getSource(), "Пол изменён.");
                    return 1;
                }));
            }
            LiteralArgumentBuilder<CommandSourceStack> settlement = Commands.literal("settlement")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
            for (SettlementPlanner.Kind kind : SettlementPlanner.Kind.values()) {
                settlement.then(Commands.literal(kind.name().toLowerCase(Locale.ROOT)).executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    int n = Builder.build(ctx.getSource().getLevel(), player.blockPosition(), kind);
                    reply(ctx.getSource(), "Построено. Жителей: " + n);
                    return n;
                }));
            }
            LiteralArgumentBuilder<CommandSourceStack> natural = Commands.literal("natural")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
            for (String value : new String[] {"on", "off"}) {
                natural.then(Commands.literal(value).executes(ctx -> {
                    Natural.setEnabled(ctx.getSource().getServer(), value.equals("on"));
                    reply(ctx.getSource(), "Естественные поселения: " + value);
                    return 1;
                }));
            }
            dispatcher.register(Commands.literal("life")
                    .then(natural)
                    .then(gender)
                    .then(settlement)
                    .then(Commands.literal("info").executes(ctx -> {
                        var player = ctx.getSource().getPlayerOrException();
                        Person me = World.player(player);
                        reply(ctx.getSource(), Menu.describe(World.society(), me));
                        return 1;
                    }))
                    .then(Commands.literal("npc").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                            .executes(ctx -> {
                                var player = ctx.getSource().getPlayerOrException();
                                Random r = new Random();
                                boolean female = r.nextBoolean();
                                Person p = World.society().add(female ? "Анна" : "Иван", female ? "Лесная" : "Лесной",
                                        female ? Sex.FEMALE : Sex.MALE, 18 + r.nextInt(30), "farmer",
                                        Trait.values()[r.nextInt(4)], false);
                                World.spawn(ctx.getSource().getLevel(), p, player.blockPosition());
                                return 1;
                            })));
        });
    }

    private static void reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
    }
}
