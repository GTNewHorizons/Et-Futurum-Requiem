package ganymedes01.etfuturum.mixins.early.observer;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityPiston;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.blocks.BlockObserver;

@Mixin(TileEntityPiston.class)
public class MixinTileEntityPiston extends TileEntity {

    @Shadow
    private Block storedBlock;
    @Shadow
    private int storedMetadata;

    /** Right after the piston has put the block down. */
    @Inject(
        method = { "clearPistonTileEntity", "updateEntity" },
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/World;notifyBlockOfNeighborChange(IIILnet/minecraft/block/Block;)V"))
    private void etfu$pulseMovedObserver(CallbackInfo ci) {
        if (storedBlock instanceof BlockObserver observer) {
            observer.onMovedByPiston(worldObj, xCoord, yCoord, zCoord, storedMetadata);
        }
    }
}
