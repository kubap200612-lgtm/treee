package pl.creators.realtrees.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import pl.creators.realtrees.ModItems;

/**
 * Dziupla wiewiórki - fragment pnia z otworem. Wiewiórka chowa w niej zapasy:
 * PPM wyjmuje żołędzie / orzechy, po pewnym czasie dziupla znów się zapełnia.
 */
public class SquirrelHollowBlock extends Block {
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty FULL = BooleanProperty.of("full");

    public SquirrelHollowBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(FULL, true));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, FULL);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite()).with(FULL, false);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!state.get(FULL) || hit.getSide() != state.get(FACING)) {
            return ActionResult.PASS;
        }
        if (!world.isClient) {
            Random r = world.random;
            BlockPos front = pos.offset(state.get(FACING));
            int acorns = 1 + r.nextInt(3);
            Block.dropStack(world, front, new ItemStack(ModItems.ACORN, acorns));
            if (r.nextFloat() < 0.5f) Block.dropStack(world, front, new ItemStack(ModItems.HAZELNUT, 1 + r.nextInt(2)));
            if (r.nextFloat() < 0.25f) Block.dropStack(world, front, new ItemStack(Items.STICK, 1 + r.nextInt(2)));
            if (r.nextFloat() < 0.15f) Block.dropStack(world, front, new ItemStack(Items.WHEAT_SEEDS, 1));
            if (r.nextFloat() < 0.04f) Block.dropStack(world, front, new ItemStack(Items.GOLD_NUGGET, 1)); // błyskotka sroki :)
            world.playSound(null, pos, SoundEvents.BLOCK_COMPOSTER_EMPTY, SoundCategory.BLOCKS, 0.8f, 1.3f);
            if (world instanceof ServerWorld sw) {
                sw.spawnParticles(ParticleTypes.POOF, front.getX() + 0.5, front.getY() + 0.5, front.getZ() + 0.5,
                        6, 0.2, 0.2, 0.2, 0.02);
            }
            world.setBlockState(pos, state.with(FULL, false), Block.NOTIFY_ALL);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.get(FULL) && random.nextInt(12) == 0) {
            world.setBlockState(pos, state.with(FULL, true), Block.NOTIFY_ALL);
        }
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
