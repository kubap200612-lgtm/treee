package pl.creators.realtrees;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Korowanie pnia siekierą daje kawałki kory (4 kawałki = blok kory). */
public final class BarkStripping {
    private BarkStripping() {}

    public static ActionResult onUse(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (world.isClient || player.isSpectator()) return ActionResult.PASS;
        ItemStack stack = player.getStackInHand(hand);
        if (!stack.isIn(ItemTags.AXES)) return ActionResult.PASS;

        BlockPos pos = hit.getBlockPos();
        BlockState state = world.getBlockState(pos);
        if (!state.isIn(BlockTags.LOGS)) return ActionResult.PASS;

        Identifier id = Registries.BLOCK.getId(state.getBlock());
        String path = id.getPath();
        boolean strippable = id.getNamespace().equals("minecraft")
                && !path.startsWith("stripped_")
                && (path.endsWith("_log") || path.endsWith("_wood") || path.endsWith("_stem") || path.endsWith("_hyphae"));
        if (!strippable) return ActionResult.PASS;

        int count = 1 + (world.random.nextFloat() < 0.35f ? 1 : 0);
        Block.dropStack(world, pos, hit.getSide(), new ItemStack(ModItems.BARK, count));
        // PASS -> vanilla dalej normalnie okoruje pień
        return ActionResult.PASS;
    }
}
