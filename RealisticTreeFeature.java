package pl.creators.realtrees.world;

import com.mojang.serialization.Codec;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import pl.creators.realtrees.ModBlocks;

import java.util.List;

/**
 * Zastępuje vanillowe drzewa (przez nadpisane pliki configured_feature) realistycznymi,
 * proceduralnymi drzewami z gałęziami, korzeniami i różnymi kształtami.
 * Działa zarówno przy generowaniu świata, jak i przy wyrastaniu sadzonek.
 */
public class RealisticTreeFeature extends Feature<RealTreeConfig> {
    private static final double TAU = Math.PI * 2;

    public RealisticTreeFeature(Codec<RealTreeConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<RealTreeConfig> ctx) {
        StructureWorldAccess world = ctx.getWorld();
        BlockPos origin = ctx.getOrigin();
        Random random = ctx.getRandom();
        RealTreeConfig cfg = ctx.getConfig();
        String sp = cfg.species();

        TreeBuilder b = switch (sp) {
            case "birch", "super_birch" -> new TreeBuilder(world, origin, random, Blocks.BIRCH_LOG.getDefaultState(), Blocks.BIRCH_LEAVES.getDefaultState());
            case "spruce", "mega_spruce", "pine", "mega_pine" -> new TreeBuilder(world, origin, random, Blocks.SPRUCE_LOG.getDefaultState(), Blocks.SPRUCE_LEAVES.getDefaultState());
            case "jungle", "jungle_no_vine", "mega_jungle" -> new TreeBuilder(world, origin, random, Blocks.JUNGLE_LOG.getDefaultState(), Blocks.JUNGLE_LEAVES.getDefaultState());
            case "acacia" -> new TreeBuilder(world, origin, random, Blocks.ACACIA_LOG.getDefaultState(), Blocks.ACACIA_LEAVES.getDefaultState());
            case "dark_oak" -> new TreeBuilder(world, origin, random, Blocks.DARK_OAK_LOG.getDefaultState(), Blocks.DARK_OAK_LEAVES.getDefaultState());
            case "cherry" -> new TreeBuilder(world, origin, random, Blocks.CHERRY_LOG.getDefaultState(), Blocks.CHERRY_LEAVES.getDefaultState());
            default -> new TreeBuilder(world, origin, random, Blocks.OAK_LOG.getDefaultState(), Blocks.OAK_LEAVES.getDefaultState());
        };

        boolean ok = switch (sp) {
            case "fancy_oak" -> oak(b, 3);
            case "swamp_oak" -> swampOak(b);
            case "birch" -> birch(b, false);
            case "super_birch" -> birch(b, true);
            case "spruce" -> spruce(b, false);
            case "mega_spruce" -> spruce(b, true);
            case "pine" -> pine(b, false);
            case "mega_pine" -> pine(b, true);
            case "jungle" -> jungle(b, false, true);
            case "jungle_no_vine" -> jungle(b, false, false);
            case "mega_jungle" -> jungle(b, true, true);
            case "acacia" -> acacia(b);
            case "dark_oak" -> darkOak(b);
            case "cherry" -> cherry(b);
            default -> oak(b, pickOakStyle(random));
        };
        if (!ok) return false;
        return b.place(cfg.bees());
    }

    private static int pickOakStyle(Random r) {
        float f = r.nextFloat();
        if (f < 0.45f) return 0;  // klasyczny
        if (f < 0.75f) return 1;  // rozłożysty, niski
        if (f < 0.93f) return 2;  // wysmukły
        return 3;                 // stary, potężny dąb
    }

    // ================================================================ DĄB

    private boolean oak(TreeBuilder b, int style) {
        int h, nMin, nMax;
        double lenMin, lenMax, pMin, pMax, sMin, sMax;
        boolean wide = false;
        switch (style) {
            case 1 -> { h = b.ri(4, 6); nMin = 4; nMax = 6; lenMin = 3.5; lenMax = 5.5; pMin = 0.15; pMax = 0.5; sMin = 0.4; sMax = 0.85; }
            case 2 -> { h = b.ri(7, 10); nMin = 3; nMax = 5; lenMin = 2.5; lenMax = 4; pMin = 0.6; pMax = 1.0; sMin = 0.5; sMax = 0.95; }
            case 3 -> { h = b.ri(9, 13); nMin = 5; nMax = 7; lenMin = 4.5; lenMax = 7; pMin = 0.2; pMax = 0.65; sMin = 0.3; sMax = 0.9; wide = b.random.nextFloat() < 0.45f; }
            default -> { h = b.ri(5, 7); nMin = 3; nMax = 5; lenMin = 3; lenMax = 5; pMin = 0.35; pMax = 0.8; sMin = 0.45; sMax = 0.9; }
        }
        if (!b.groundOk(wide)) return false;
        h = b.fit(h, wide, 4);
        if (h < 0) return false;

        List<Vec3d> c = b.trunk(h, b.rf(-1.6, 1.6), b.rf(-1.6, 1.6), wide);
        b.roots(style == 3 ? b.ri(3, 4) : b.ri(1, 3), style == 3 ? 2 : 1, false);

        int n = b.ri(nMin, nMax);
        double yaw0 = b.rf(0, TAU);
        for (int i = 0; i < n; i++) {
            double yaw = yaw0 + i * TAU / n + b.rf(-0.45, 0.45);
            int y = Math.max(2, Math.min(h - 1, (int) (h * b.rf(sMin, sMax))));
            Vec3d s = b.center(c, y);
            double len = b.rf(lenMin, lenMax);
            double pitch = b.rf(pMin, pMax);
            Vec3d e = b.branch(s, yaw, pitch, len);
            double big = style == 3 ? 0.4 : 0;
            b.blob(e.add(0, 0.5, 0), b.rf(2.2, 2.9) + big, b.rf(1.6, 2.1) + big * 0.5, b.rf(2.2, 2.9) + big);

            int subs = style == 3 ? b.ri(1, 2) : (b.random.nextFloat() < 0.65f ? 1 : 0);
            for (int k = 0; k < subs; k++) {
                Vec3d m = s.lerp(e, b.rf(0.4, 0.7));
                double yaw2 = yaw + (b.random.nextBoolean() ? 1 : -1) * b.rf(0.6, 1.1);
                Vec3d e2 = b.branch(m, yaw2, pitch + b.rf(0.1, 0.4), len * b.rf(0.4, 0.6));
                b.blob(e2.add(0, 0.4, 0), b.rf(1.7, 2.3), b.rf(1.3, 1.8), b.rf(1.7, 2.3));
            }
        }
        Vec3d top = b.center(c, h - 1);
        b.blob(top.add(0, 1.0, 0), b.rf(2.5, 3.2), b.rf(2.0, 2.6), b.rf(2.5, 3.2));

        b.appleChance = style == 3 ? 0.03f : 0.035f;
        b.fungusChance = style == 3 ? 0.45f : 0.18f;
        b.mossyChance = style == 3 ? 0.55f : 0.1f;
        b.hollowBlock = ModBlocks.OAK_HOLLOW;
        b.hollowChance = style == 3 ? 0.3f : 0.12f;
        return true;
    }

    private boolean swampOak(TreeBuilder b) {
        if (!b.groundOk(false)) return false;
        int h = b.fit(b.ri(5, 7), false, 4);
        if (h < 0) return false;
        List<Vec3d> c = b.trunk(h, b.rf(-2, 2), b.rf(-2, 2), false);
        b.roots(b.ri(2, 4), 1, false);
        int n = b.ri(3, 5);
        double yaw0 = b.rf(0, TAU);
        for (int i = 0; i < n; i++) {
            double yaw = yaw0 + i * TAU / n + b.rf(-0.4, 0.4);
            int y = Math.max(2, Math.min(h - 1, (int) (h * b.rf(0.5, 0.9))));
            Vec3d e = b.branch(b.center(c, y), yaw, b.rf(0.1, 0.35), b.rf(3, 4.5));
            b.blob(e.add(0, 0.4, 0), b.rf(2.4, 3.0), b.rf(1.4, 1.8), b.rf(2.4, 3.0));
        }
        b.blob(b.center(c, h - 1).add(0, 0.8, 0), 2.8, 1.9, 2.8);
        b.hangBelow(0.12f);
        b.vineChance = 0.35f;
        b.trunkVineChance = 0.3f;
        b.mossyChance = 0.85f;
        b.fungusChance = 0.3f;
        b.appleChance = 0.015f;
        return true;
    }

    // ================================================================ BRZOZA

    private boolean birch(TreeBuilder b, boolean tall) {
        if (!b.groundOk(false)) return false;
        int h = b.fit(tall ? b.ri(11, 15) : b.ri(7, 10), false, 5);
        if (h < 0) return false;
        List<Vec3d> c = b.trunk(h, b.rf(-1.2, 1.2), b.rf(-1.2, 1.2), false);
        b.roots(b.ri(0, 2), 1, false);

        int n = b.ri(3, 6);
        double yaw0 = b.rf(0, TAU);
        for (int i = 0; i < n; i++) {
            double yaw = yaw0 + i * TAU / n + b.rf(-0.5, 0.5);
            int y = Math.max(2, Math.min(h - 1, (int) (h * b.rf(0.45, 0.95))));
            Vec3d e = b.branch(b.center(c, y), yaw, b.rf(0.7, 1.15), b.rf(1.5, 2.8));
            b.blob(e.add(0, 0.3, 0), 1.6, 1.9, 1.6);
        }
        Vec3d mid = b.center(c, (int) (h * 0.72));
        double r = b.rf(2.0, 2.6);
        b.blob(mid.add(0, 0.5, 0), r, h * 0.33, r);
        b.blob(b.center(c, h - 1).add(0, 1.2, 0), 1.4, 1.7, 1.4);

        b.fungusChance = 0.35f; // huba brzozowa :)
        b.hollowBlock = ModBlocks.BIRCH_HOLLOW;
        b.hollowChance = 0.1f;
        return true;
    }

    // ================================================================ ŚWIERK / SOSNA

    private boolean spruce(TreeBuilder b, boolean mega) {
        if (!b.groundOk(mega)) return false;
        int h = b.fit(mega ? b.ri(18, 26) : b.ri(9, 15), mega, 6);
        if (h < 0) return false;
        List<Vec3d> c = b.trunk(h, b.rf(-0.7, 0.7), b.rf(-0.7, 0.7), mega);
        b.roots(mega ? 4 : b.ri(1, 3), mega ? 2 : 1, false);

        int start = mega ? b.ri(3, 5) : b.ri(2, 3);
        double maxR = mega ? b.rf(4.6, 5.6) : b.rf(2.8, 3.5);
        int[][] dirs = mega
                ? new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}}
                : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int y = start; y < h; y++) {
            double t = (double) (y - start) / (h - start);
            double r = maxR * Math.pow(1 - t, 0.85) + 0.7;
            Vec3d cc = b.center(c, y);
            if ((y - start) % 2 == 0) {
                b.disc(cc, r, true);
                if (r >= 2) {
                    for (int[] d : dirs) {
                        if (b.random.nextFloat() < 0.25f) continue;
                        double len = (r - 1.2) * (d[0] != 0 && d[1] != 0 ? 0.7 : 1.0);
                        if (len < 1) continue;
                        b.line(cc, cc.add(d[0] * len, 0, d[1] * len));
                    }
                }
            } else {
                b.disc(cc, r * 0.55, false);
            }
        }
        Vec3d top = b.center(c, h - 1);
        BlockPos tp = BlockPos.ofFloored(top);
        b.addLeaf(tp.up());
        b.addLeaf(tp.up(2));
        if (b.random.nextBoolean()) b.addLeaf(tp.up(3));
        for (Direction d : Direction.Type.HORIZONTAL) b.addLeaf(tp.up().offset(d));

        b.fungusChance = 0.1f;
        b.hollowBlock = ModBlocks.SPRUCE_HOLLOW;
        b.hollowChance = 0.07f;
        b.mossyChance = mega ? 0.4f : 0.05f;
        return true;
    }

    private boolean pine(TreeBuilder b, boolean mega) {
        if (!b.groundOk(mega)) return false;
        int h = b.fit(mega ? b.ri(20, 28) : b.ri(12, 17), mega, 7);
        if (h < 0) return false;
        List<Vec3d> c = b.trunk(h, b.rf(-1.5, 1.5), b.rf(-1.5, 1.5), mega);
        b.roots(mega ? 4 : b.ri(1, 2), mega ? 2 : 1, false);

        int crown = (int) (h * (mega ? 0.62 : 0.58));
        // suche kikuty gałęzi pod koroną
        int stubs = b.ri(2, 4);
        for (int i = 0; i < stubs; i++) {
            int y = b.ri(3, Math.max(3, crown - 1));
            double yaw = b.rf(0, TAU);
            b.branch(b.center(c, y), yaw, b.rf(-0.1, 0.2), b.rf(1.2, 2.2));
        }
        double maxR = mega ? b.rf(3.2, 4.0) : b.rf(2.2, 2.8);
        for (int y = crown; y < h; y++) {
            double t = (double) (y - crown) / (h - crown);
            double r = maxR * Math.pow(1 - t, 0.7) + 0.6;
            Vec3d cc = b.center(c, y);
            if ((y - crown) % 2 == 0) {
                b.disc(cc, r, true);
                if (r >= 2) {
                    double yaw0 = b.rf(0, TAU);
                    for (int k = 0; k < 4; k++) {
                        b.branch(cc, yaw0 + k * TAU / 4, b.rf(0.0, 0.25), r - 1);
                    }
                }
            } else {
                b.disc(cc, r * 0.6, false);
            }
        }
        BlockPos tp = BlockPos.ofFloored(b.center(c, h - 1));
        b.addLeaf(tp.up());
        b.addLeaf(tp.up(2));
        for (Direction d : Direction.Type.HORIZONTAL) b.addLeaf(tp.up().offset(d));

        b.hollowBlock = ModBlocks.SPRUCE_HOLLOW;
        b.hollowChance = 0.05f;
        b.fungusChance = 0.12f;
        return true;
    }

    // ================================================================ DŻUNGLA

    private boolean jungle(TreeBuilder b, boolean mega, boolean vines) {
        if (!b.groundOk(mega)) return false;
        int h = b.fit(mega ? b.ri(20, 28) : b.ri(9, 14), mega, 6);
        if (h < 0) return false;
        List<Vec3d> c = b.trunk(h, b.rf(-1.2, 1.2), b.rf(-1.2, 1.2), mega);
        if (mega) b.roots(4, 3, true);  // korzenie przyporowe
        else b.roots(b.ri(1, 3), 2, b.random.nextBoolean());

        int n = mega ? b.ri(4, 6) : b.ri(2, 3);
        double yaw0 = b.rf(0, TAU);
        for (int i = 0; i < n; i++) {
            double yaw = yaw0 + i * TAU / n + b.rf(-0.4, 0.4);
            int y = Math.max(3, Math.min(h - 1, (int) (h * b.rf(mega ? 0.6 : 0.65, 0.95))));
            Vec3d s = b.center(c, y);
            double len = mega ? b.rf(4, 6) : b.rf(2.5, 4);
            double pitch = b.rf(0.15, 0.45);
            Vec3d e = b.branch(s, yaw, pitch, len);
            double rr = mega ? b.rf(3.0, 3.6) : b.rf(2.4, 3.0);
            b.blob(e.add(0, 0.6, 0), rr, mega ? b.rf(1.6, 2.0) : b.rf(1.4, 1.8), rr);
            if (mega && b.random.nextBoolean()) {
                Vec3d e2 = b.branch(s.lerp(e, 0.55), yaw + b.rf(-1, 1), pitch + 0.2, len * 0.5);
                b.blob(e2.add(0, 0.5, 0), 2.2, 1.5, 2.2);
            }
        }
        Vec3d top = b.center(c, h - 1);
        b.blob(top.add(0, 1.0, 0), mega ? 3.8 : 3.0, mega ? 2.2 : 1.9, mega ? 3.8 : 3.0);
        b.hangBelow(0.08f);

        if (vines) {
            b.vineChance = mega ? 0.18f : 0.12f;
            b.trunkVineChance = mega ? 0.35f : 0.25f;
        }
        b.cocoaCount = b.random.nextFloat() < 0.85f ? (mega ? b.ri(3, 7) : b.ri(1, 4)) : 0;
        return true;
    }

    // ================================================================ AKACJA

    private boolean acacia(TreeBuilder b) {
        if (!b.groundOk(false)) return false;
        int h = b.fit(b.ri(3, 5), false, 3);
        if (h < 0) return false;
        List<Vec3d> c = b.trunk(h, 0, 0, false);
        b.roots(b.ri(1, 2), 1, false);

        int forks = b.random.nextFloat() < 0.35f ? 3 : 2;
        double yaw0 = b.rf(0, TAU);
        for (int f = 0; f < forks; f++) {
            double yaw = yaw0 + f * TAU / forks + b.rf(-0.4, 0.4);
            Vec3d s = b.center(c, h - 1 - (f == 2 ? 1 : 0));
            double len = b.rf(3, 5);
            Vec3d e = b.branch(s, yaw, b.rf(0.45, 0.8), len);
            Vec3d e2 = b.branch(e, yaw, 1.2, 1.0);
            double r = b.rf(2.6, 3.4);
            b.disc(e2, r, false);
            b.disc(e2.add(0, 1, 0), r * 0.6, false);
            if (b.random.nextBoolean()) {
                Vec3d m = s.lerp(e, 0.5);
                Vec3d e3 = b.branch(m, yaw + b.rf(0.8, 1.4) * (b.random.nextBoolean() ? 1 : -1), 0.6, 2);
                b.disc(e3.add(0, 0.5, 0), 1.8, false);
                b.disc(e3.add(0, 1.5, 0), 1.0, false);
            }
        }
        return true;
    }

    // ================================================================ CIEMNY DĄB

    private boolean darkOak(TreeBuilder b) {
        if (!b.groundOk(true)) return false;
        int h = b.fit(b.ri(6, 9), true, 4);
        if (h < 0) return false;
        List<Vec3d> c = b.trunk(h, b.rf(-1, 1), b.rf(-1, 1), true);
        b.roots(b.ri(3, 4), 2, false);

        int n = b.ri(4, 6);
        double yaw0 = b.rf(0, TAU);
        for (int i = 0; i < n; i++) {
            double yaw = yaw0 + i * TAU / n + b.rf(-0.4, 0.4);
            int y = Math.max(2, Math.min(h - 1, (int) (h * b.rf(0.4, 0.9))));
            Vec3d e = b.branch(b.center(c, y), yaw, b.rf(0.2, 0.5), b.rf(3, 5));
            b.blob(e.add(0, 0.7, 0), b.rf(2.8, 3.5), b.rf(2.0, 2.6), b.rf(2.8, 3.5));
        }
        b.blob(b.center(c, h - 1).add(0, 1.2, 0), 3.6, 2.6, 3.6);

        b.mossyChance = 0.5f;
        b.fungusChance = 0.35f;
        return true;
    }

    // ================================================================ WIŚNIA

    private boolean cherry(TreeBuilder b) {
        if (!b.groundOk(false)) return false;
        int h = b.fit(b.ri(3, 5), false, 3);
        if (h < 0) return false;
        List<Vec3d> c = b.trunk(h, b.rf(-1, 1), b.rf(-1, 1), false);
        b.roots(b.ri(1, 2), 1, false);

        int n = b.ri(2, 4);
        double yaw0 = b.rf(0, TAU);
        for (int i = 0; i < n; i++) {
            double yaw = yaw0 + i * TAU / n + b.rf(-0.5, 0.5);
            Vec3d s = b.center(c, h - 1 - b.random.nextInt(2));
            Vec3d e = b.branch(s, yaw, b.rf(0.3, 0.65), b.rf(3.5, 5.5));
            double r = b.rf(2.8, 3.4);
            b.blob(e.add(0, 0.3, 0), r, b.rf(1.6, 2.0), r);
        }
        b.blob(b.center(c, h - 1).add(0, 1.0, 0), 2.2, 1.6, 2.2);
        b.hangBelow(0.25f);
        return true;
    }
}
