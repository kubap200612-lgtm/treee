package pl.creators.realtrees;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameRules;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.creators.realtrees.world.ModFeatures;

public class RealTrees implements ModInitializer {
    public static final String MOD_ID = "realtrees";
    public static final Logger LOGGER = LoggerFactory.getLogger("RealTrees");

    /** /gamerule realTreesFalling false  -> wyłącza fizykę spadających drzew */
    public static GameRules.Key<GameRules.BooleanRule> TREE_FALLING;

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModBlocks.init();
        ModItems.init();
        ModParticles.init();
        ModFeatures.init();

        TREE_FALLING = GameRuleRegistry.register("realTreesFalling", GameRules.Category.MISC,
                GameRuleFactory.createBooleanRule(true));

        // Fizyka ścinania drzew
        PlayerBlockBreakEvents.AFTER.register(TreeFeller::onLogBroken);
        // Kora przy korowaniu siekierą
        UseBlockCallback.EVENT.register(BarkStripping::onUse);

        // Zwalone, omszałe kłody w lasach
        addFallen("fallen_oak_log", BiomeSelectors.tag(BiomeTags.IS_FOREST));
        addFallen("fallen_birch_log", BiomeSelectors.includeByKey(BiomeKeys.BIRCH_FOREST, BiomeKeys.OLD_GROWTH_BIRCH_FOREST));
        addFallen("fallen_spruce_log", BiomeSelectors.tag(BiomeTags.IS_TAIGA));
        addFallen("fallen_jungle_log", BiomeSelectors.tag(BiomeTags.IS_JUNGLE));

        LOGGER.info("Realistyczne Drzewa by CreatorS - załadowano");
    }

    private static void addFallen(String name, java.util.function.Predicate<net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext> selector) {
        BiomeModifications.addFeature(selector, GenerationStep.Feature.VEGETAL_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, id(name)));
    }
}
