package pl.creators.realtrees.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.gen.feature.FeatureConfig;

/**
 * species: oak, fancy_oak, swamp_oak, birch, super_birch, spruce, mega_spruce, pine, mega_pine,
 *          jungle, jungle_no_vine, mega_jungle, acacia, dark_oak, cherry
 * bees: szansa na gniazdo pszczół
 */
public record RealTreeConfig(String species, float bees) implements FeatureConfig {
    public static final Codec<RealTreeConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("species").forGetter(RealTreeConfig::species),
            Codec.FLOAT.optionalFieldOf("bees", 0.0f).forGetter(RealTreeConfig::bees)
    ).apply(i, RealTreeConfig::new));
}
