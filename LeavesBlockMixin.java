package pl.creators.realtrees.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.creators.realtrees.ModParticles;

/** Klient: liście drzew (nie postawione przez gracza) czasem gubią spadający liść. */
@Mixin(LeavesBlock.class)
public class LeavesBlockMixin {
    @Inject(method = "randomDisplayTick", at = @At("TAIL"), require = 0)
    private void realtrees$fallingLeaves(BlockState state, World world, BlockPos pos, Random random, CallbackInfo ci) {
        if (random.nextInt(30) != 0) return;
        if (state.get(LeavesBlock.PERSISTENT)) return;
        if (state.isOf(Blocks.CHERRY_LEAVES) || state.isOf(Blocks.PALE_OAK_LEAVES)) return; // mają własne
        BlockPos below = pos.down();
        if (!world.getBlockState(below).isAir()) return;

        int color = MinecraftClient.getInstance().getBlockColors().getColor(state, world, pos, 0);
        if (color == -1) color = 0x59AE30;
        float r = ((color >> 16) & 0xFF) / 255f;
        float g = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        // jesienny akcent: niektóre liście są pożółkłe
        if (random.nextInt(6) == 0) {
            r = Math.min(1f, r * 0.6f + 0.45f);
            g = Math.min(1f, g * 0.8f + 0.1f);
            b = b * 0.4f;
        }
        world.addParticle(ModParticles.FALLING_LEAF,
                pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(), r, g, b);
    }
}
