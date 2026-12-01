package pl.creators.realtrees;

import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import pl.creators.realtrees.block.AppleFruitBlock;
import pl.creators.realtrees.block.BracketFungusBlock;
import pl.creators.realtrees.block.SquirrelHollowBlock;

import java.util.function.Function;

public final class ModBlocks {
    private ModBlocks() {}

    public static final Block BARK_BLOCK = register("bark_block", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.BROWN).strength(2.0f).sounds(BlockSoundGroup.WOOD).burnable(), true);

    public static final Block MOSSY_BARK_BLOCK = register("mossy_bark_block", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).strength(2.0f).sounds(BlockSoundGroup.WOOD).burnable(), true);

    public static final Block OAK_HOLLOW = register("oak_hollow", SquirrelHollowBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).strength(2.0f).sounds(BlockSoundGroup.WOOD).burnable().ticksRandomly(), true);

    public static final Block BIRCH_HOLLOW = register("birch_hollow", SquirrelHollowBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).strength(2.0f).sounds(BlockSoundGroup.WOOD).burnable().ticksRandomly(), true);

    public static final Block SPRUCE_HOLLOW = register("spruce_hollow", SquirrelHollowBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.SPRUCE_BROWN).strength(2.0f).sounds(BlockSoundGroup.WOOD).burnable().ticksRandomly(), true);

    public static final Block BRACKET_FUNGUS = register("bracket_fungus", BracketFungusBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.ORANGE).strength(0.4f).sounds(BlockSoundGroup.FUNGUS)
                    .nonOpaque().noCollision().pistonBehavior(PistonBehavior.DESTROY), true);

    public static final Block APPLE_FRUIT = register("apple_fruit", AppleFruitBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.RED).strength(0.2f).sounds(BlockSoundGroup.AZALEA_LEAVES)
                    .nonOpaque().noCollision().ticksRandomly().pistonBehavior(PistonBehavior.DESTROY), false);

    private static Block register(String name, Function<AbstractBlock.Settings, Block> factory,
                                  AbstractBlock.Settings settings, boolean withItem) {
        RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, RealTrees.id(name));
        Block block = factory.apply(settings.registryKey(key));
        Registry.register(Registries.BLOCK, key, block);
        if (withItem) {
            RegistryKey<Item> itemKey = RegistryKey.of(RegistryKeys.ITEM, RealTrees.id(name));
            Registry.register(Registries.ITEM, itemKey, new BlockItem(block, new Item.Settings().registryKey(itemKey)));
        }
        return block;
    }

    public static void init() {
        FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
        fire.add(BARK_BLOCK, 5, 5);
        fire.add(MOSSY_BARK_BLOCK, 5, 5);
        fire.add(OAK_HOLLOW, 5, 5);
        fire.add(BIRCH_HOLLOW, 5, 5);
        fire.add(SPRUCE_HOLLOW, 5, 5);
        fire.add(BRACKET_FUNGUS, 30, 60);
    }
}
