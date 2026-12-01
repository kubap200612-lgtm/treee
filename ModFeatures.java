package pl.creators.realtrees.world;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.world.gen.feature.Feature;
import pl.creators.realtrees.RealTrees;

public final class ModFeatures {
    private ModFeatures() {}

    public static final Feature<RealTreeConfig> REALISTIC_TREE =
            Registry.register(Registries.FEATURE, RealTrees.id("realistic_tree"), new RealisticTreeFeature(RealTreeConfig.CODEC));

    public static final Feature<RealTreeConfig> FALLEN_LOG =
            Registry.register(Registries.FEATURE, RealTrees.id("fallen_log"), new FallenLogFeature(RealTreeConfig.CODEC));

    public static void init() {}
}
