package pl.creators.realtrees.world;

import net.minecraft.block.*;
import net.minecraft.block.entity.BeehiveBlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import pl.creators.realtrees.ModBlocks;
import pl.creators.realtrees.block.AppleFruitBlock;
import pl.creators.realtrees.block.BracketFungusBlock;
import pl.creators.realtrees.block.SquirrelHollowBlock;

import java.util.*;

/**
 * Proceduralny "rysownik" drzewa. Najpierw zbiera pozycje pni, korzeni i liści,
 * potem stawia je w świecie, licząc poprawny dystans liści (żeby nie usychały).
 */
public class TreeBuilder {
    /** maksymalny zasięg w poziomie od środka drzewa (bezpieczny dla generowania chunków) */
    public static final int MAX_R = 12;

    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private static final Direction[] ALL = Direction.values();

    final StructureWorldAccess world;
    final BlockPos origin;
    final Random random;
    final BlockState log;
    final BlockState leaves;

    final Map<BlockPos, BlockState> logs = new LinkedHashMap<>();
    final Set<BlockPos> roots = new HashSet<>();
    final Set<BlockPos> leafSet = new LinkedHashSet<>();
    final List<BlockPos> trunk = new ArrayList<>();
    boolean wide;
    int height;

    // dekoracje
    float appleChance = 0f;
    float vineChance = 0f;
    float trunkVineChance = 0f;
    float fungusChance = 0f;
    float mossyChance = 0f;
    float hollowChance = 0f;
    Block hollowBlock = null;
    int cocoaCount = 0;

    public TreeBuilder(StructureWorldAccess world, BlockPos origin, Random random, BlockState log, BlockState leaves) {
        this.world = world;
        this.origin = origin.toImmutable();
        this.random = random;
        this.log = log;
        this.leaves = leaves;
    }

    // ------------------------------------------------------------------ helpers

    public double rf(double a, double b) {
        return a + random.nextDouble() * (b - a);
    }

    public int ri(int a, int b) {
        return a + random.nextInt(b - a + 1);
    }

    public Vec3d rel(double x, double y, double z) {
        return new Vec3d(origin.getX() + 0.5 + x, origin.getY() + 0.5 + y, origin.getZ() + 0.5 + z);
    }

    public static Vec3d dir(double yaw, double pitch) {
        double cp = Math.cos(pitch);
        return new Vec3d(cp * Math.cos(yaw), Math.sin(pitch), cp * Math.sin(yaw));
    }

    boolean inBounds(BlockPos p) {
        return Math.abs(p.getX() - origin.getX()) <= MAX_R
                && Math.abs(p.getZ() - origin.getZ()) <= MAX_R
                && !world.isOutOfHeightLimit(p);
    }

    static boolean canReplace(BlockState s) {
        return s.isAir()
                || s.isIn(BlockTags.LEAVES)
                || s.isIn(BlockTags.SAPLINGS)
                || s.isOf(Blocks.VINE)
                || (s.isReplaceable() && s.getFluidState().isEmpty());
    }

    static boolean canReplaceLeaf(BlockState s) {
        if (s.isIn(BlockTags.LEAVES)) {
            return !s.contains(LeavesBlock.PERSISTENT) || !s.get(LeavesBlock.PERSISTENT);
        }
        return s.isAir() || s.isOf(Blocks.VINE) || (s.isReplaceable() && s.getFluidState().isEmpty());
    }

    // ------------------------------------------------------------------ space checks

    /** Sprawdza podłoże pod pniem. */
    public boolean groundOk(boolean wide) {
        int n = wide ? 2 : 1;
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                BlockState below = world.getBlockState(origin.add(x, -1, z));
                if (x == 0 && z == 0) {
                    if (!below.isIn(BlockTags.DIRT)) return false;
                } else if (below.isAir() || !below.getFluidState().isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Zwraca wysokość pnia, która się zmieści (lub -1). */
    public int fit(int h, boolean wide, int min) {
        int n = wide ? 2 : 1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < n; x++) {
                for (int z = 0; z < n; z++) {
                    BlockPos p = origin.add(x, y, z);
                    if (world.isOutOfHeightLimit(p.up(3)) || !canReplace(world.getBlockState(p))) {
                        int got = y - 1;
                        return got >= min ? got : -1;
                    }
                }
            }
        }
        return h;
    }

    // ------------------------------------------------------------------ geometry

    void putLog(BlockPos p, Direction.Axis axis) {
        if (!inBounds(p) || logs.containsKey(p)) return;
        BlockState s = log;
        if (s.contains(Properties.AXIS)) s = s.with(Properties.AXIS, axis);
        logs.put(p.toImmutable(), s);
    }

    void putRoot(BlockPos p, Direction.Axis axis) {
        if (!inBounds(p) || logs.containsKey(p)) return;
        putLog(p, axis);
        roots.add(p.toImmutable());
    }

    static Direction.Axis dominant(Vec3d v) {
        double ax = Math.abs(v.x), ay = Math.abs(v.y), az = Math.abs(v.z);
        if (ay >= ax && ay >= az) return Direction.Axis.Y;
        return ax >= az ? Direction.Axis.X : Direction.Axis.Z;
    }

    /** Linia z bloków połączonych ścianami (ważne dla fizyki ścinania). */
    public List<BlockPos> line(Vec3d a, Vec3d b) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos.Mutable cur = new BlockPos.Mutable(MathHelper.floor(a.x), MathHelper.floor(a.y), MathHelper.floor(a.z));
        BlockPos end = BlockPos.ofFloored(b);
        Direction.Axis visual = dominant(b.subtract(a));
        putLog(cur, visual);
        out.add(cur.toImmutable());
        int guard = 0;
        while (!cur.equals(end) && guard++ < 96) {
            double dx = b.x - (cur.getX() + 0.5);
            double dy = b.y - (cur.getY() + 0.5);
            double dz = b.z - (cur.getZ() + 0.5);
            double ax = end.getX() != cur.getX() ? Math.abs(dx) : -1;
            double ay = end.getY() != cur.getY() ? Math.abs(dy) : -1;
            double az = end.getZ() != cur.getZ() ? Math.abs(dz) : -1;
            if (ay >= ax && ay >= az) {
                cur.move(0, end.getY() > cur.getY() ? 1 : -1, 0);
            } else if (ax >= az) {
                cur.move(end.getX() > cur.getX() ? 1 : -1, 0, 0);
            } else {
                cur.move(0, 0, end.getZ() > cur.getZ() ? 1 : -1);
            }
            // kłoda zawsze ułożona wzdłuż głównego kierunku gałęzi
            putLog(cur, visual);
            out.add(cur.toImmutable());
        }
        return out;
    }

    public Vec3d branch(Vec3d start, double yaw, double pitch, double len) {
        Vec3d end = start.add(dir(yaw, pitch).multiply(len));
        line(start, end);
        return end;
    }

    /** Pień (opcjonalnie 2x2) z naturalnym pochyleniem. Zwraca środki kolejnych pięter pnia. */
    public List<Vec3d> trunk(int h, double leanX, double leanZ, boolean wide) {
        this.wide = wide;
        this.height = h;
        List<Vec3d> centers = new ArrayList<>();
        int[][] corners = wide ? new int[][]{{0, 0}, {1, 0}, {0, 1}, {1, 1}} : new int[][]{{0, 0}};
        Vec3d prev = rel(0, 0, 0);
        centers.add(prev);
        for (int[] c : corners) trunk.addAll(line(prev.add(c[0], 0, c[1]), prev.add(c[0], 0, c[1])));
        for (int y = 1; y < h; y++) {
            double t = (double) y / h;
            Vec3d cur = rel(Math.round(leanX * t * t), y, Math.round(leanZ * t * t));
            for (int[] c : corners) {
                trunk.addAll(line(prev.add(c[0], 0, c[1]), cur.add(c[0], 0, c[1])));
            }
            centers.add(cur);
            prev = cur;
        }
        return centers;
    }

    /** Środek pnia na danej wysokości (dla 2x2 - środek kwadratu). */
    public Vec3d center(List<Vec3d> centers, int y) {
        Vec3d c = centers.get(MathHelper.clamp(y, 0, centers.size() - 1));
        return wide ? c.add(0.5, 0, 0.5) : c;
    }

    /** Korzenie wystające nad ziemię + schodzące w glebę. buttress = korzenie przyporowe (dżungla). */
    public void roots(int count, int length, boolean buttress) {
        List<Direction> dirs = new ArrayList<>(Arrays.asList(HORIZONTAL));
        Collections.shuffle(dirs, new java.util.Random(random.nextLong()));
        for (int i = 0; i < Math.min(count, 4); i++) {
            Direction d = dirs.get(i);
            BlockPos start;
            if (wide) {
                int x = d.getOffsetX() == 1 ? 2 : d.getOffsetX() == -1 ? -1 : random.nextInt(2);
                int z = d.getOffsetZ() == 1 ? 2 : d.getOffsetZ() == -1 ? -1 : random.nextInt(2);
                start = origin.add(x, 0, z);
            } else {
                start = origin.offset(d);
            }
            for (int k = 0; k < length; k++) {
                BlockPos p = start.offset(d, k);
                BlockState below = world.getBlockState(p.down());
                if (below.isAir() || !below.getFluidState().isEmpty()) break;
                putRoot(p, d.getAxis());
                putRoot(p.down(), d.getAxis());
                if (buttress) {
                    int fin = length - k;
                    for (int j = 1; j <= fin; j++) putRoot(p.up(j), Direction.Axis.Y);
                }
            }
            BlockPos tip = start.offset(d, length).down();
            if (world.getBlockState(tip).isIn(BlockTags.DIRT)) putRoot(tip, d.getAxis());
        }
    }

    public void addLeaf(BlockPos p) {
        if (inBounds(p)) leafSet.add(p.toImmutable());
    }

    /** Elipsoida liści z postrzępioną krawędzią. */
    public void blob(Vec3d c, double rx, double ry, double rz) {
        int x0 = MathHelper.floor(c.x - rx), x1 = MathHelper.floor(c.x + rx);
        int y0 = MathHelper.floor(c.y - ry), y1 = MathHelper.floor(c.y + ry);
        int z0 = MathHelper.floor(c.z - rz), z1 = MathHelper.floor(c.z + rz);
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    double nx = (x + 0.5 - c.x) / rx;
                    double ny = (y + 0.5 - c.y) / ry;
                    double nz = (z + 0.5 - c.z) / rz;
                    double d = nx * nx + ny * ny + nz * nz;
                    if (d > 1.0) continue;
                    if (d > 0.55 && random.nextFloat() < (d - 0.55) * 1.3) continue;
                    addLeaf(new BlockPos(x, y, z));
                }
            }
        }
    }

    /** Płaski dysk liści (świerk, akacja). droop = opadające krawędzie. */
    public void disc(Vec3d c, double r, boolean droop) {
        int y = MathHelper.floor(c.y);
        int x0 = MathHelper.floor(c.x - r - 1), x1 = MathHelper.floor(c.x + r + 1);
        int z0 = MathHelper.floor(c.z - r - 1), z1 = MathHelper.floor(c.z + r + 1);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double dx = x + 0.5 - c.x, dz = z + 0.5 - c.z;
                double d = Math.sqrt(dx * dx + dz * dz);
                double edge = r - random.nextDouble() * 0.7;
                if (d <= edge) addLeaf(new BlockPos(x, y, z));
                if (droop && d > r - 1.4 && d <= r + 0.2 && random.nextFloat() < 0.55) {
                    addLeaf(new BlockPos(x, y - 1, z));
                }
            }
        }
    }

    /** Zwisające liście pod koroną (wiśnia, dżungla, bagno). */
    public void hangBelow(float chance) {
        List<BlockPos> copy = new ArrayList<>(leafSet);
        for (BlockPos p : copy) {
            if (leafSet.contains(p.down()) || logs.containsKey(p.down())) continue;
            if (random.nextFloat() < chance) {
                addLeaf(p.down());
                if (random.nextFloat() < 0.35f) addLeaf(p.down(2));
            }
        }
    }

    // ------------------------------------------------------------------ placement

    public boolean place(float beeChance) {
        // dekoracje zmieniające pień
        applyMossAndHollow();

        Set<BlockPos> placedLogs = new HashSet<>();
        for (Map.Entry<BlockPos, BlockState> e : logs.entrySet()) {
            BlockPos p = e.getKey();
            BlockState cur = world.getBlockState(p);
            boolean ok = canReplace(cur) || (roots.contains(p) && cur.isIn(BlockTags.DIRT));
            if (ok) {
                world.setBlockState(p, e.getValue(), Block.NOTIFY_ALL | Block.FORCE_STATE);
                placedLogs.add(p);
            }
        }
        if (placedLogs.isEmpty()) return false;

        // liście: dystans od najbliższego pnia (max 6, inaczej by usychały)
        Set<BlockPos> candidates = new HashSet<>();
        for (BlockPos p : leafSet) {
            if (!logs.containsKey(p) && canReplaceLeaf(world.getBlockState(p))) candidates.add(p);
        }
        Map<BlockPos, Integer> dist = new HashMap<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (BlockPos l : placedLogs) {
            for (Direction d : ALL) {
                BlockPos n = l.offset(d);
                if (candidates.contains(n) && !dist.containsKey(n)) {
                    dist.put(n, 1);
                    queue.add(n);
                }
            }
        }
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            int dp = dist.get(p);
            if (dp >= 6) continue;
            for (Direction d : ALL) {
                BlockPos n = p.offset(d);
                if (candidates.contains(n) && !dist.containsKey(n)) {
                    dist.put(n, dp + 1);
                    queue.add(n);
                }
            }
        }
        for (Map.Entry<BlockPos, Integer> e : dist.entrySet()) {
            BlockState s = leaves;
            if (s.contains(LeavesBlock.DISTANCE)) s = s.with(LeavesBlock.DISTANCE, e.getValue());
            if (s.contains(LeavesBlock.PERSISTENT)) s = s.with(LeavesBlock.PERSISTENT, false);
            world.setBlockState(e.getKey(), s, Block.NOTIFY_ALL | Block.FORCE_STATE);
        }
        Set<BlockPos> placedLeaves = dist.keySet();

        // grunt pod pniem
        int n = wide ? 2 : 1;
        for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) {
            BlockPos g = origin.add(x, -1, z);
            if (world.getBlockState(g).isOf(Blocks.GRASS_BLOCK)) world.setBlockState(g, Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
        }

        decorate(placedLogs, placedLeaves, beeChance);
        return true;
    }

    private List<BlockPos> trunkBetween(int minDy, int maxDy) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : trunk) {
            int dy = p.getY() - origin.getY();
            if (dy >= minDy && dy <= maxDy) out.add(p);
        }
        return out;
    }

    private void applyMossAndHollow() {
        if (mossyChance > 0 && random.nextFloat() < mossyChance) {
            BlockState moss = ModBlocks.MOSSY_BARK_BLOCK.getDefaultState();
            for (BlockPos p : trunkBetween(0, 1)) {
                float c = p.getY() == origin.getY() ? 0.75f : 0.4f;
                if (random.nextFloat() < c) logs.put(p, moss);
            }
            for (BlockPos r : roots) {
                if (r.getY() >= origin.getY() && random.nextFloat() < 0.5f) logs.put(r, moss);
            }
        }
        if (hollowBlock != null && random.nextFloat() < hollowChance && height >= 5) {
            List<BlockPos> opts = trunkBetween(2, Math.min(4, height - 2));
            if (!opts.isEmpty()) {
                BlockPos p = opts.get(random.nextInt(opts.size()));
                Direction d = HORIZONTAL[random.nextInt(4)];
                if (!logs.containsKey(p.offset(d))) {
                    logs.put(p, hollowBlock.getDefaultState()
                            .with(SquirrelHollowBlock.FACING, d)
                            .with(SquirrelHollowBlock.FULL, true));
                }
            }
        }
    }

    private boolean isAir(BlockPos p) {
        return world.getBlockState(p).isAir();
    }

    private void decorate(Set<BlockPos> placedLogs, Set<BlockPos> placedLeaves, float beeChance) {
        // jabłka pod liśćmi dębu
        if (appleChance > 0) {
            BlockState apple = ModBlocks.APPLE_FRUIT.getDefaultState();
            for (BlockPos p : placedLeaves) {
                BlockPos below = p.down();
                if (random.nextFloat() < appleChance && isAir(below)) {
                    world.setBlockState(below, apple.with(AppleFruitBlock.AGE, random.nextInt(3)), Block.NOTIFY_ALL);
                }
            }
        }
        // pnącza zwisające z liści
        if (vineChance > 0) {
            for (BlockPos p : placedLeaves) {
                if (random.nextFloat() >= vineChance) continue;
                Direction d = HORIZONTAL[random.nextInt(4)];
                BlockPos q = p.offset(d);
                if (isAir(q)) hangVine(q, d.getOpposite(), ri(1, 5));
            }
        }
        // pnącza na pniu
        if (trunkVineChance > 0) {
            for (BlockPos t : trunk) {
                if (!placedLogs.contains(t)) continue;
                for (Direction d : HORIZONTAL) {
                    if (random.nextFloat() >= trunkVineChance) continue;
                    BlockPos q = t.offset(d);
                    if (isAir(q)) hangVine(q, d.getOpposite(), 1);
                }
            }
        }
        // kakao na drzewach tropikalnych
        if (cocoaCount > 0) {
            List<BlockPos> opts = trunkBetween(1, Math.max(2, (int) (height * 0.6)));
            for (int i = 0; i < cocoaCount * 3 && cocoaCount > 0 && !opts.isEmpty(); i++) {
                BlockPos t = opts.get(random.nextInt(opts.size()));
                if (!placedLogs.contains(t)) continue;
                Direction d = HORIZONTAL[random.nextInt(4)];
                BlockPos q = t.offset(d);
                if (!isAir(q)) continue;
                world.setBlockState(q, Blocks.COCOA.getDefaultState()
                        .with(CocoaBlock.FACING, d.getOpposite())
                        .with(CocoaBlock.AGE, random.nextInt(3)), Block.NOTIFY_LISTENERS);
                cocoaCount--;
            }
        }
        // huby
        if (fungusChance > 0 && random.nextFloat() < fungusChance) {
            List<BlockPos> opts = trunkBetween(0, 4);
            int count = ri(1, 3);
            for (int i = 0; i < count * 3 && count > 0 && !opts.isEmpty(); i++) {
                BlockPos t = opts.get(random.nextInt(opts.size()));
                if (!placedLogs.contains(t)) continue;
                Direction d = HORIZONTAL[random.nextInt(4)];
                BlockPos q = t.offset(d);
                if (!isAir(q)) continue;
                BlockState f = ModBlocks.BRACKET_FUNGUS.getDefaultState().with(BracketFungusBlock.FACING, d);
                world.setBlockState(q, f, Block.NOTIFY_LISTENERS);
                // kilka hub jedna nad drugą
                if (random.nextBoolean() && placedLogs.contains(t.up()) && isAir(q.up())) {
                    world.setBlockState(q.up(), f, Block.NOTIFY_LISTENERS);
                }
                count--;
            }
        }
        // gniazdo pszczół
        if (beeChance > 0 && random.nextFloat() < beeChance) {
            List<BlockPos> opts = trunkBetween(2, 4);
            for (BlockPos t : opts) {
                BlockPos q = t.offset(Direction.SOUTH);
                if (!placedLogs.contains(t) || !isAir(q)) continue;
                world.setBlockState(q, Blocks.BEE_NEST.getDefaultState().with(BeehiveBlock.FACING, Direction.SOUTH), Block.NOTIFY_LISTENERS);
                world.getBlockEntity(q, BlockEntityType.BEEHIVE).ifPresent(hive -> {
                    int bees = 2 + random.nextInt(2);
                    for (int i = 0; i < bees; i++) hive.addBee(BeehiveBlockEntity.BeeData.create(random.nextInt(599)));
                });
                break;
            }
        }
    }

    private void hangVine(BlockPos start, Direction face, int len) {
        BlockState vine = Blocks.VINE.getDefaultState().with(VineBlock.getFacingProperty(face), true);
        for (int i = 0; i < len; i++) {
            BlockPos p = start.down(i);
            if (!isAir(p)) break;
            world.setBlockState(p, vine, Block.NOTIFY_LISTENERS);
        }
    }
}
