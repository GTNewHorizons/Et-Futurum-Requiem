package ganymedes01.etfuturum.mixins.early.pistons;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import ganymedes01.etfuturum.api.PistonBehaviorRegistry;
import ganymedes01.etfuturum.pistons.PistonGroup;

@Mixin(BlockPistonBase.class)
public class MixinBlockPistonBase {

    /** Vanilla asks first: if it can't even push the straight line, there is no need to look for more. */
    @WrapOperation(
        method = "updatePistonState",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/BlockPistonBase;canExtend(Lnet/minecraft/world/World;IIII)Z"))
    private boolean etfu$canPushGroup(World world, int x, int y, int z, int side, Operation<Boolean> original) {
        return original.call(world, x, y, z, side) && new PistonGroup(world, x, y, z, side, true).isMovable();
    }

    /** Only wraps this call and not the method, because OpenComputers calls that for a robot that is no piston. */
    @WrapOperation(
        method = "onBlockEventReceived",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/BlockPistonBase;tryExtend(Lnet/minecraft/world/World;IIII)Z"))
    private boolean etfu$pushGroup(BlockPistonBase piston, World world, int x, int y, int z, int side,
        Operation<Boolean> original) {
        PistonGroup group = new PistonGroup(world, x, y, z, side, true);
        if (!group.isSticky()) return original.call(piston, world, x, y, z, side);
        if (!group.isMovable()) return false;

        group.move();
        // The way is free now, so vanilla only extends the head
        boolean extended = original.call(piston, world, x, y, z, side);
        group.addHead();
        group.notifyNeighbours();
        return extended;
    }

    /** Vanilla would pull a sticky block alone, and also blocks that never stick. */
    @WrapOperation(
        method = "onBlockEventReceived",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/BlockPistonBase;canPushBlock(Lnet/minecraft/block/Block;Lnet/minecraft/world/World;IIIZ)Z"))
    private boolean etfu$leaveSpecialBlocks(Block block, World world, int x, int y, int z, boolean mayBreak,
        Operation<Boolean> original) {
        int meta = world.getBlockMetadata(x, y, z);
        return !PistonBehaviorRegistry.isStickyBlock(block, meta)
            && !PistonBehaviorRegistry.isNonStickyBlock(block, meta)
            && original.call(block, world, x, y, z, mayBreak);
    }

    /** Here vanilla has pulled the head in and left the block in front of it. */
    @Inject(
        method = "onBlockEventReceived",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;setBlockToAir(III)Z",
            ordinal = 1,
            shift = At.Shift.AFTER))
    private void etfu$pullGroup(World world, int x, int y, int z, int eventId, int side,
        CallbackInfoReturnable<Boolean> cir) {
        PistonGroup group = new PistonGroup(world, x, y, z, side, false);
        if (group.isSticky() && group.isMovable()) {
            group.move();
            group.notifyNeighbours();
        }
    }
}
