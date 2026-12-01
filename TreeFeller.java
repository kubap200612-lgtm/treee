package pl.creators.realtrees;

import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.*;

/**
 * Fizyka drzew: po ścięciu pnia wszystko, co traci kontakt z ziemią, przewraca się
 * w kierunku, w którym patrzy gracz (wyższe części lecą dalej - efekt "padającego drzewa").
 * Kucnięcie (Shift) podczas ścinania = zwykłe ścinanie bez przewracania.
 */
public final class TreeFeller {
    private TreeFeller() {}

    private static final int MAX_LOGS = 1500;
    private static final int MAX_LEAVES = 3500;
    private static final int LEAF_REACH = 6;

    private static final Direction[] DIRS = Direction.values();

    public static void onLogBroken(World world, PlayerEntity player, BlockPos pos, BlockState state, BlockEntity be) {
        if (world.isClient || !(world instanceof ServerWorld sw)) return;
        if (!state.isIn(BlockTags.LOGS)) return;
        if (player.isSneaking()) return;
        if (!sw.getGameRules().getBoolean(RealTrees.TREE_FALLING)) return;

        Direction fallDir = player.getHorizontalFacing();
        Set<BlockPos> handled = new HashSet<>();

        for (Direction d : DIRS) {
            BlockPos start = pos.offset(d);
            if (handled.contains(start)) continue;
            if (!world.getBlockState(start).isIn(BlockTags.LOGS)) continue;

            Set<BlockPos> component = collectLogs(world, start, pos);
            handled.addAll(component);
            if (component.isEmpty() || component.size() > MAX_LOGS) continue;
            if (isGrounded(world, component)) continue;

            int minY = Integer.MAX_VALUE;
            for (BlockPos p : component) minY = Math.min(minY, p.getY());
            // Tylko część NAD/OBOK miejsca cięcia może się przewrócić
            if (minY < pos.getY()) continue;

            Set<BlockPos> leaves = collectLeaves(world, component);
            // Zabezpieczenie: musi to być prawdziwe drzewo (naturalne liście), nie budowla gracza
            if (leaves.size() < 6) continue;

            topple(sw, pos, component, leaves, fallDir);
        }
    }

    private static Set<BlockPos> collectLogs(World world, BlockPos start, BlockPos broken) {
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            for (Direction d : DIRS) {
                BlockPos n = p.offset(d);
                if (n.equals(broken) || visited.contains(n)) continue;
                if (world.getBlockState(n).isIn(BlockTags.LOGS)) {
                    visited.add(n);
                    if (visited.size() > MAX_LOGS) return visited;
                    queue.add(n);
                }
            }
        }
        return visited;
    }

    /** Drzewo "stoi", jeśli którykolwiek kawałek pnia opiera się na solidnym podłożu (nie na pniu/liściach). */
    private static boolean isGrounded(World world, Set<BlockPos> logs) {
        for (BlockPos p : logs) {
            BlockPos below = p.down();
            if (logs.contains(below)) continue;
            BlockState s = world.getBlockState(below);
            if (s.isAir() || s.isIn(BlockTags.LOGS) || s.isIn(BlockTags.LEAVES) || s.isReplaceable()) continue;
            if (!s.getFluidState().isEmpty() && s.getCollisionShape(world, below).isEmpty()) continue;
            return true;
        }
        return false;
    }

    private static Set<BlockPos> collectLeaves(World world, Set<BlockPos> logs) {
        Map<BlockPos, Integer> dist = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos l : logs) {
            for (Direction d : DIRS) {
                BlockPos n = l.offset(d);
                if (dist.containsKey(n) || logs.contains(n)) continue;
                if (isNaturalLeaf(world.getBlockState(n))) {
                    dist.put(n, 1);
                    queue.add(n);
                }
            }
        }
        while (!queue.isEmpty() && dist.size() < MAX_LEAVES) {
            BlockPos p = queue.poll();
            int dp = dist.get(p);
            if (dp >= LEAF_REACH) continue;
            for (Direction d : DIRS) {
                BlockPos n = p.offset(d);
                if (dist.containsKey(n) || logs.contains(n)) continue;
                BlockState s = world.getBlockState(n);
                if (!isNaturalLeaf(s)) continue;
                // nie zabieraj liści, które należą do innego drzewa (bliżej innego pnia)
                if (s.contains(LeavesBlock.DISTANCE) && s.get(LeavesBlock.DISTANCE) < dp + 1 - 2) continue;
                dist.put(n, dp + 1);
                queue.add(n);
            }
        }
        return dist.keySet();
    }

    private static boolean isNaturalLeaf(BlockState s) {
        return s.isIn(BlockTags.LEAVES) && s.contains(LeavesBlock.PERSISTENT) && !s.get(LeavesBlock.PERSISTENT);
    }

    private static void topple(ServerWorld world, BlockPos cut, Set<BlockPos> logs, Set<BlockPos> leaves, Direction dir) {
        int maxH = 1;
        for (BlockPos p : logs) maxH = Math.max(maxH, p.getY() - cut.getY() + 1);

        world.playSound(null, cut, SoundEvents.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, SoundCategory.BLOCKS, 1.0f, 0.5f);
        world.playSound(null, cut.up(Math.min(maxH, 8)), SoundEvents.BLOCK_AZALEA_LEAVES_BREAK, SoundCategory.BLOCKS, 1.5f, 0.6f);

        // Najpierw liście (żeby nie zdążyły zaktualizować odległości), potem pnie
        for (BlockPos p : leaves) {
            BlockState s = world.getBlockState(p);
            if (!isNaturalLeaf(s)) continue;
            BlockState falling = s.with(LeavesBlock.DISTANCE, 7); // po upadku korona powoli usycha
            spawnFalling(world, p, falling, cut, dir, false);
        }
        for (BlockPos p : logs) {
            BlockState s = world.getBlockState(p);
            if (!s.isIn(BlockTags.LOGS)) continue;
            BlockState falling = s;
            if (s.contains(Properties.AXIS)) {
                falling = s.with(Properties.AXIS, dir.getAxis()); // pień ląduje na leżąco
            }
            spawnFalling(world, p, falling, cut, dir, true);
            if (world.random.nextInt(3) == 0) {
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, s),
                        p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.05);
            }
        }
    }

    private static void spawnFalling(ServerWorld world, BlockPos p, BlockState state, BlockPos cut, Direction dir, boolean log) {
        double h = Math.max(0.5, p.getY() - cut.getY() + 0.5);
        // Prędkość pozioma rośnie z wysokością -> wierzchołek ląduje ~h bloków od pnia
        double horizontal = 0.17 * Math.sqrt(h) + world.random.nextDouble() * 0.03;
        // Boczne przesunięcie względem osi upadku też "obraca się" razem z drzewem
        FallingBlockEntity e = FallingBlockEntity.spawnFromBlock(world, p, state);
        e.dropItem = log;
        if (log) e.setHurtEntities(1.5f, 20);
        e.setVelocity(dir.getOffsetX() * horizontal, 0.08 + world.random.nextDouble() * 0.04, dir.getOffsetZ() * horizontal);
        e.velocityModified = true;
    }
}
