package ganymedes01.etfuturum.mixins.early.pistons;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BlockPistonBase.class)
public interface PistonAccessor {

    @Invoker("canPushBlock")
    static boolean etfu$canPushBlock(Block block, World world, int x, int y, int z, boolean mayBreak) {
        throw new AssertionError();
    }
}
