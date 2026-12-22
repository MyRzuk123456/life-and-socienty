package dev.lifesociety.world;

import dev.lifesociety.core.SettlementPlanner.Kind;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Поселения появляются по мере исследования обычного мира: не больше одного на квадрат 384×384,
 * только на ровной суше и там, где игроки почти не бывали.
 */
public final class Natural {
    private static final int CELL = 384;
    private static final Set<String> done = new HashSet<>();
    private static boolean enabled = true;
    private static int ticks;

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            done.clear();
            enabled = true;
            try {
                if (Files.exists(file(server))) {
                    for (String line : Files.readAllLines(file(server))) {
                        if (line.equals("off")) enabled = false;
                        else done.add(line);
                    }
                }
            } catch (IOException e) {
                enabled = false;
                System.err.println("[Life & Society] список поселений не прочитан: " + e);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!enabled || ++ticks % 100 != 0 || World.society() == null) return;
            for (ServerPlayer player : server.overworld().players()) check(server.overworld(), player.blockPosition());
        });
    }

    public static void setEnabled(MinecraftServer server, boolean value) {
        enabled = value;
        save(server);
    }

    private static void check(ServerLevel level, BlockPos at) {
        int cx = Math.floorDiv(at.getX(), CELL), cz = Math.floorDiv(at.getZ(), CELL);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                String key = (cx + dx) + ":" + (cz + dz);
                if (done.contains(key)) continue;
                Random r = new Random(level.getSeed() ^ ((long) (cx + dx) * 341873128712L + (long) (cz + dz) * 132897987541L));
                int x = (cx + dx) * CELL + 64 + r.nextInt(CELL - 128);
                int z = (cz + dz) * CELL + 64 + r.nextInt(CELL - 128);
                double distance = Math.hypot(x - at.getX(), z - at.getZ());
                if (distance < 48 || distance > 96 || !loaded(level, x, z)) continue;
                int roll = r.nextInt(100);
                Kind kind = roll < 50 ? Kind.CAMP : roll < 85 ? Kind.VILLAGE : Kind.CITY;
                done.add(key);
                if (suitable(level, x, z, kind == Kind.CAMP ? 14 : kind == Kind.VILLAGE ? 28 : 45)) {
                    Builder.build(level, new BlockPos(x, 0, z), kind);
                }
                save(level.getServer());
                return;
            }
        }
    }

    private static boolean loaded(ServerLevel level, int x, int z) {
        for (int dx = -64; dx <= 64; dx += 16)
            for (int dz = -64; dz <= 64; dz += 16)
                if (!level.hasChunk((x + dx) >> 4, (z + dz) >> 4)) return false;
        return true;
    }

    private static boolean suitable(ServerLevel level, int x, int z, int radius) {
        if (level.getChunk(x >> 4, z >> 4).getInhabitedTime() > 20 * 60 * 5) return false;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int dx = -radius; dx <= radius; dx += radius) {
            for (int dz = -radius; dz <= radius; dz += radius) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
                if (!level.getBlockState(new BlockPos(x + dx, y - 1, z + dz)).getFluidState().isEmpty()) return false;
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
        }
        return max - min <= 6;
    }

    private static Path file(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("lifesociety_regions.txt");
    }

    private static void save(MinecraftServer server) {
        List<String> lines = new ArrayList<>(done);
        if (!enabled) lines.add("off");
        try {
            Files.write(file(server), lines);
        } catch (IOException e) {
            System.err.println("[Life & Society] список поселений не сохранён: " + e);
        }
    }
}
