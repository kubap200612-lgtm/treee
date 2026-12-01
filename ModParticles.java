package pl.creators.realtrees;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

public final class ModParticles {
    private ModParticles() {}

    /** Spadający liść - kolor przekazywany w parametrach prędkości (r, g, b). */
    public static final SimpleParticleType FALLING_LEAF =
            Registry.register(Registries.PARTICLE_TYPE, RealTrees.id("falling_leaf"), FabricParticleTypes.simple());

    public static void init() {}
}
