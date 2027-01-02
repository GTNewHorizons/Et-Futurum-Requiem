package ganymedes01.etfuturum.mixins.early.observer;

import net.minecraft.block.material.Material;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityNote;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.blocks.BlockObserver;
import ganymedes01.etfuturum.ducks.INoteBlockInstrument;

@Mixin(TileEntityNote.class)
public class MixinTileEntityNote extends TileEntity implements INoteBlockInstrument {

    @Unique
    private static final String ETFU$INSTRUMENT = "etfuInstrument";

    /** -1 until it is known. Worlds from before this was saved don't have it. */
    @Unique
    private byte etfu$instrument = -1;

    @Inject(
        method = "changePitch",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/tileentity/TileEntityNote;markDirty()V"))
    private void etfu$observeNote(CallbackInfo ci) {
        BlockObserver.notifyObserversOf(worldObj, xCoord, yCoord, zCoord);
    }

    @Override
    public boolean etfu$updateInstrument() {
        Material below = worldObj.getBlock(xCoord, yCoord - 1, zCoord)
            .getMaterial();
        // The same numbers as in TileEntityNote.triggerNote
        int now = below == Material.rock ? 1
            : below == Material.sand ? 2 : below == Material.glass ? 3 : below == Material.wood ? 4 : 0;
        if (now == etfu$instrument) {
            return false;
        }
        boolean changed = etfu$instrument != -1;
        etfu$instrument = (byte) now;
        markDirty();
        return changed;
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void etfu$saveInstrument(NBTTagCompound compound, CallbackInfo ci) {
        if (etfu$instrument != -1) {
            compound.setByte(ETFU$INSTRUMENT, etfu$instrument);
        }
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void etfu$loadInstrument(NBTTagCompound compound, CallbackInfo ci) {
        etfu$instrument = compound.hasKey(ETFU$INSTRUMENT) ? compound.getByte(ETFU$INSTRUMENT) : -1;
    }
}
