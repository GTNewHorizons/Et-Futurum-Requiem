package ganymedes01.etfuturum.mixins.early.observer;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.ForgeDirection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import ganymedes01.etfuturum.blocks.BlockObserver;
import ganymedes01.etfuturum.blocks.IBlockObserver;

@Mixin(World.class)
public abstract class MixinWorld {

    @Shadow
    public boolean isRemote;

    @Shadow
    public abstract boolean blockExists(int p_72899_1_, int p_72899_2_, int p_72899_3_);

    @Shadow
    public abstract Block getBlock(int p_147439_1_, int p_147439_2_, int p_147439_3_);

    /** The order of normal block updates. */
    @Unique
    private static final ForgeDirection[] etfu$NOTIFY_ORDER = { ForgeDirection.WEST, ForgeDirection.EAST,
        ForgeDirection.DOWN, ForgeDirection.UP, ForgeDirection.NORTH, ForgeDirection.SOUTH };

    private int observedX, observedY, observedZ;

    private void etfu$notifySurroundingObservers(int x, int y, int z, Block block) {
        observedX = x;
        observedY = y;
        observedZ = z;
        for (ForgeDirection side : etfu$NOTIFY_ORDER) {
            int sideX = x + side.offsetX;
            int sideY = y + side.offsetY;
            int sideZ = z + side.offsetZ;
            // Never loads a chunk, that caused MC-123860
            if (blockExists(sideX, sideY, sideZ)) {
                etfu$notifyObserver(sideX, sideY, sideZ, block);
            }
        }
    }

    private void etfu$notifyObserver(int x, int y, int z, Block otherBlock) {
        Block observer = getBlock(x, y, z);
        if (observer instanceof IBlockObserver) {
            ((IBlockObserver) observer)
                .observedNeighborChange((World) (Object) this, x, y, z, otherBlock, observedX, observedY, observedZ);
        }
    }

    private static boolean etfu$shouldObserverNotify(int flag) {
        return ((flag & 1) != 0 || (flag & 16) == 0);
    }

    @Inject(method = "markAndNotifyBlock", at = @At("TAIL"), remap = false)
    private void notifyObserverOnSkippedNeighborUpdate(int x, int y, int z, Chunk chunk, Block oldBlock, Block newBlock,
        int flag, CallbackInfo ci) {
        /* Ensure that observers are also notified */
        if (BlockObserver.areNotificationsEnabled() && !this.isRemote && etfu$shouldObserverNotify(flag)) {
            etfu$notifySurroundingObservers(x, y, z, newBlock);
        }
    }

    @Inject(method = "setBlockMetadataWithNotify", at = @At("RETURN"))
    private void notifyObserverOnSkippedNeighborUpdate(int x, int y, int z, int meta, int flag,
        CallbackInfoReturnable<Boolean> cir) {
        /* Ensure that observers are also notified */
        if (BlockObserver.areNotificationsEnabled() && !this.isRemote
            && cir.getReturnValue()
            && etfu$shouldObserverNotify(flag)) {
            etfu$notifySurroundingObservers(x, y, z, getBlock(x, y, z));
        }
    }

}
