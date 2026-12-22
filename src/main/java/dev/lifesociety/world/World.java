package dev.lifesociety.world;

import dev.lifesociety.GenderData;
import dev.lifesociety.core.*;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.storage.LevelResource;

/** Держит общество текущего мира: загрузка, сохранение, смена дней. */
public final class World {
    private static Society society;
    private static int ticks;

    public static Society society() { return society; }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Path file = file(server);
            try {
                society = Files.exists(file) ? SaveCodec.load(file, System.nanoTime()) : new Society(System.nanoTime());
                society.startAt(server.overworld().getOverworldClockTime() / 24000L);
            } catch (IOException e) {
                // Лучше не запускать мир, чем молча затереть повреждённое сохранение.
                throw new UncheckedIOException(e);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(World::save);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (society == null || ++ticks % 200 != 0) return;
            long today = server.overworld().getOverworldClockTime() / 24000L;
            if (today > society.day()) {
                long steps = Math.min(30, today - society.day());
                while (today - society.day() > steps) society.nextDay();
                for (long i = 0; i < steps; i++) { simulate(server); society.nextDay(); }
                save(server);
            }
        });
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("lifesociety.dat");
    }

    public static void save(MinecraftServer server) {
        if (society == null) return;
        try {
            SaveCodec.save(society, file(server));
        } catch (IOException e) {
            System.err.println("[Life & Society] не удалось сохранить: " + e);
        }
    }

    public static Person player(ServerPlayer player) {
        boolean female = Boolean.TRUE.equals(player.getAttached(GenderData.FEMALE));
        return society.ensurePlayer(player.getUUID(), player.getName().getString(), female ? Sex.FEMALE : Sex.MALE);
    }

    private static void simulate(MinecraftServer server) {
        List<UUID> npcs = society.people().stream()
                .filter(p -> !p.player() && !society.dead(p.id())).map(Person::id).toList();
        society.simulateDay(npcs);
        // Загруженные супруги переезжают в один дом.
        for (UUID id : npcs) {
            if (society.get(id).sex() != Sex.FEMALE) continue;
            FamilyTree.of(society, id).spouse().filter(x -> !x.player()).ifPresent(spouse -> {
                for (ServerLevel level : server.getAllLevels()) {
                    if (level.getEntity(id) instanceof Resident a && level.getEntity(spouse.id()) instanceof Resident b
                            && a.home() != null) {
                        b.setHomeTo(a.home(), 24);
                    }
                }
            });
        }
        // Дети у NPC появляются, только когда родитель загружен: иначе некуда поставить ребёнка.
        Random random = new Random();
        for (UUID id : npcs) {
            Person mother = society.get(id);
            if (mother.sex() != Sex.FEMALE || random.nextInt(20) != 0) continue;
            for (ServerLevel level : server.getAllLevels()) {
                if (!(level.getEntity(id) instanceof Resident entity)) continue;
                FamilyTree.of(society, id).spouse()
                        .filter(s -> !s.player() && s.sex() == Sex.MALE)
                        .flatMap(s -> society.haveChild(id, s.id(), childName(random)))
                        .ifPresent(child -> spawn(level, child, entity.blockPosition()));
            }
        }
    }

    public static String childName(Random r) {
        return "?";
    }

    /** Пол ребёнка выбирается ядром, поэтому имя даётся после рождения. */
    public static Person named(Person child) {
        if (!child.firstName().equals("?")) return child;
        String[] names = child.sex() == Sex.FEMALE
                ? new String[] {"Мила", "Вера", "Злата", "Нина", "Яна"}
                : new String[] {"Мирон", "Лев", "Глеб", "Савва", "Олег"};
        String last = child.lastName();
        if (child.sex() == Sex.FEMALE && last.endsWith("ой")) last = last.substring(0, last.length() - 2) + "ая";
        if (child.sex() == Sex.MALE && last.endsWith("ая")) last = last.substring(0, last.length() - 2) + "ой";
        society.rename(child.id(), names[new Random().nextInt(names.length)], last);
        return society.get(child.id());
    }

    public static void spawn(ServerLevel level, Person person, BlockPos pos) {
        person = named(person);
        Resident entity = ModEntities.RESIDENT.create(level, EntitySpawnReason.COMMAND);
        if (entity == null) return;
        entity.setUUID(person.id());
        entity.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        entity.apply(person, society.day());
        entity.setHomeTo(pos, 24);
        entity.setPersistenceRequired();
        level.addFreshEntity(entity);
    }
}
