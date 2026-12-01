package pl.creators.realtrees;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.render.RenderLayer;
import pl.creators.realtrees.client.FallingLeafParticle;

public class RealTreesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),
                ModBlocks.OAK_HOLLOW, ModBlocks.BIRCH_HOLLOW, ModBlocks.SPRUCE_HOLLOW,
                ModBlocks.APPLE_FRUIT, ModBlocks.BRACKET_FUNGUS);
        ParticleFactoryRegistry.getInstance().register(ModParticles.FALLING_LEAF, FallingLeafParticle.Factory::new);
    }
}
