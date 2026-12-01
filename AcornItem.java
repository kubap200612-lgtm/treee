package pl.creators.realtrees.item;

import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Żołądź - można zjeść albo posadzić na ziemi (wyrośnie sadzonka dębu). */
public class AcornItem extends Item {
    public AcornItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext ctx) {
        World world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        if (ctx.getSide() == Direction.UP
                && world.getBlockState(pos).isIn(BlockTags.DIRT)
                && world.getBlockState(pos.up()).isAir()) {
            if (!world.isClient) {
                world.setBlockState(pos.up(), Blocks.OAK_SAPLING.getDefaultState());
                world.playSound(null, pos.up(), SoundEvents.ITEM_CROP_PLANT, SoundCategory.BLOCKS, 1.0f, 1.0f);
                ctx.getStack().decrementUnlessCreative(1, ctx.getPlayer());
            }
            return ActionResult.SUCCESS;
        }
        return super.useOnBlock(ctx);
    }
}
