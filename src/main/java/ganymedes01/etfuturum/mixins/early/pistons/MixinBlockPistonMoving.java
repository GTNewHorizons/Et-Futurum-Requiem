package ganymedes01.etfuturum.mixins.early.pistons;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.tileentity.TileEntityPiston;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Facing;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import ganymedes01.etfuturum.pistons.IMovingBlock;

@Mixin(BlockPistonMoving.class)
public class MixinBlockPistonMoving {

    /**
     * Vanilla makes a pulled block solid in all of its new place at once, and that squeezes out items before slime can
     * throw them. Here it becomes solid as far as it has come, like a pushed one.
     */
    @WrapOperation(
        method = "getCollisionBoundingBoxFromPool",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/BlockPistonMoving;func_149964_a(Lnet/minecraft/world/World;IIILnet/minecraft/block/Block;FI)Lnet/minecraft/util/AxisAlignedBB;"))
    private AxisAlignedBB etfu$growWithPulledBlock(BlockPistonMoving self, World world, int x, int y, int z,
        Block block, float cutOff, int side, Operation<AxisAlignedBB> original, @Local TileEntityPiston moving) {
        if (!moving.isExtending() && ((IMovingBlock) moving).etfu$isInGroup()) {
            cutOff = 1 - cutOff;
            side = Facing.oppositeSide[side];
        }
        return original.call(self, world, x, y, z, block, cutOff, side);
    }
}
