package pl.creators.realtrees.world;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import pl.creators.realtrees.ModBlocks;
import pl.creators.realtrees.block.BracketFungusBlock;

/** Zwalony, omszały pień leżący na ściółce - z mchem, grzybami i hubami. */
public class FallenLogFeature extends Feature<RealTreeConfig> {
    public FallenLogFeature(Codec<RealTreeConfig> codec) {
        super(codec);
    }

    @Override
    public boolean generate(FeatureContext<RealTreeConfig> ctx) {
        StructureWorldAccess world = ctx.getWorld();
        Random random = ctx.getRandom();
        BlockPos origin = ctx.getOrigin();
        BlockState log = switch (ctx.getConfig().species()) {
            case "birch" -> Blocks.BIRCH_LOG.getDefaultState();
            case "spruce" -> Blocks.SPRUCE_LOG.getDefaultState();
            case "jungle" -> Blocks.JUNGLE_LOG.getDefaultState();
            default -> Blocks.OAK_LOG.getDefaultState();
        };
        Direction dir = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        int len = 3 + random.nextInt(4);

        for (int i = 0; i < len; i++) {
            BlockPos p = origin.offset(dir, i);
            BlockState here = world.getBlockState(p);
            BlockState below = world.getBlockState(p.down());
            if (!(here.isAir() || (here.isReplaceable() && here.getFluidState().isEmpty()))) return false;
            if (!below.isSolidBlock(world, p.down())) return false;
        }

        BlockState lying = log.with(Properties.AXIS, dir.getAxis());
        for (int i = 0; i < len; i++) {
            BlockPos p = origin.offset(dir, i);
            BlockState s = random.nextFloat() < 0.18f ? ModBlocks.MOSSY_BARK_BLOCK.getDefaultState() : lying;
            world.setBlockState(p, s, Block.NOTIFY_LISTENERS);

            BlockPos up = p.up();
            if (world.getBlockState(up).isAir()) {
                float f = random.nextFloat();
                if (f < 0.45f) world.setBlockState(up, Blocks.MOSS_CARPET.getDefaultState(), Block.NOTIFY_LISTENERS);
                else if (f < 0.55f) world.setBlockState(up, (random.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM).getDefaultState(), Block.NOTIFY_LISTENERS);
            }
            if (random.nextFloat() < 0.15f) {
                Direction side = random.nextBoolean() ? dir.rotateYClockwise() : dir.rotateYCounterclockwise();
                BlockPos q = p.offset(side);
                if (world.getBlockState(q).isAir()) {
                    world.setBlockState(q, ModBlocks.BRACKET_FUNGUS.getDefaultState().with(BracketFungusBlock.FACING, side), Block.NOTIFY_LISTENERS);
                }
            }
        }
        return true;
    }
}
