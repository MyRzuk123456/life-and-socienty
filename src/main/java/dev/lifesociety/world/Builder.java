package dev.lifesociety.world;

import dev.lifesociety.core.SettlementPlanner;
import dev.lifesociety.core.SettlementPlanner.Plot;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Ставит простые постройки по плану и заселяет их. Меняет ландшафт внутри участков. */
public final class Builder {
    public static int build(ServerLevel level, BlockPos center, SettlementPlanner.Kind kind) {
        var plan = SettlementPlanner.plan(World.society(), kind, level.getRandom().nextLong());
        int count = 0;
        for (Plot plot : plan.plots()) {
            int x = center.getX() + plot.x(), z = center.getZ() + plot.z();
            BlockPos base = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            fill(level, base, -3, -1, -3, 3, -1, 3, Blocks.DIRT);
            fill(level, base, -3, 0, -3, 3, 6, 3, Blocks.AIR);
            switch (plot.building()) {
                case HOUSE -> house(level, base, Blocks.OAK_PLANKS, Blocks.OAK_LOG, 3);
                case SHOP -> house(level, base, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, 3);
                case TOWN_HALL -> house(level, base, Blocks.STONE_BRICKS, Blocks.STRIPPED_OAK_LOG, 5);
                case GUARD_POST -> house(level, base, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, 4);
                case TENT -> {
                    fill(level, base, -2, 0, -2, -2, 0, 2, Blocks.SPRUCE_PLANKS);
                    fill(level, base, 2, 0, -2, 2, 0, 2, Blocks.SPRUCE_PLANKS);
                    fill(level, base, -1, 1, -2, -1, 1, 2, Blocks.SPRUCE_PLANKS);
                    fill(level, base, 1, 1, -2, 1, 1, 2, Blocks.SPRUCE_PLANKS);
                    fill(level, base, 0, 2, -2, 0, 2, 2, Blocks.SPRUCE_PLANKS);
                    bed(level, base);
                }
                case CAMPFIRE -> set(level, base, Blocks.CAMPFIRE);
                case STORAGE -> { set(level, base, Blocks.CHEST); set(level, base.east(2), Blocks.HAY_BLOCK); }
                case WELL -> {
                    fill(level, base, -1, -1, -1, 1, 0, 1, Blocks.COBBLESTONE);
                    set(level, base, Blocks.WATER);
                }
                case FARM -> {
                    fill(level, base, -3, -1, -3, 3, -1, 3, Blocks.FARMLAND);
                    fill(level, base, 0, -1, -3, 0, -1, 3, Blocks.WATER);
                    fill(level, base, -3, 0, -3, -1, 0, 3, Blocks.WHEAT);
                    fill(level, base, 1, 0, -3, 3, 0, 3, Blocks.WHEAT);
                }
                case MARKET -> {
                    for (int dx : new int[] {-2, 2})
                        for (int dz : new int[] {-2, 2}) fill(level, base, dx, 0, dz, dx, 2, dz, Blocks.OAK_FENCE);
                    fill(level, base, -2, 3, -2, 2, 3, 2, Blocks.HAY_BLOCK);
                    fill(level, base, -1, 0, 1, 1, 0, 1, Blocks.BARREL);
                }
                case SQUARE -> fill(level, base, -3, -1, -3, 3, -1, 3, Blocks.STONE_BRICKS);
            }
            for (int i = 0; i < plot.residents().size(); i++) {
                UUID id = plot.residents().get(i);
                World.spawn(level, World.society().get(id), base.offset(i % 2, 0, i / 2 - 1));
                count++;
            }
        }
        World.save(level.getServer());
        return count;
    }

    private static void house(ServerLevel level, BlockPos base, Block wall, Block corner, int height) {
        fill(level, base, -3, -1, -3, 3, -1, 3, Blocks.COBBLESTONE);
        fill(level, base, -3, 0, -3, 3, height - 1, 3, wall);
        fill(level, base, -2, 0, -2, 2, height - 1, 2, Blocks.AIR);
        fill(level, base, -3, height, -3, 3, height, 3, wall);
        for (int dx : new int[] {-3, 3})
            for (int dz : new int[] {-3, 3}) fill(level, base, dx, 0, dz, dx, height - 1, dz, corner);
        fill(level, base, 0, 0, 3, 0, 1, 3, Blocks.AIR);
        set(level, base.offset(0, 0, -2), Blocks.TORCH);
        for (int x : new int[] {-2, 2}) {
            bed(level, base.offset(x, 0, -1));
            bed(level, base.offset(x, 0, 2));
        }
    }

    /** Кровать изголовьем на север; foot — нижняя часть. */
    private static void bed(ServerLevel level, BlockPos foot) {
        var state = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("red_bed")).defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        level.setBlock(foot, state.setValue(BlockStateProperties.BED_PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
        level.setBlock(foot.north(), state.setValue(BlockStateProperties.BED_PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
    }

    private static void fill(ServerLevel level, BlockPos base, int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(x1, y1, z1), base.offset(x2, y2, z2))) set(level, pos, block);
    }

    private static void set(ServerLevel level, BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState());
    }
}
