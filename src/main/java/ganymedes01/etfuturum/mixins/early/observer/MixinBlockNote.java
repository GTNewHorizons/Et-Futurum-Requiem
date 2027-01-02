package ganymedes01.etfuturum.mixins.early.observer;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockNote;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.blocks.BlockObserver;
import ganymedes01.etfuturum.ducks.INoteBlockInstrument;

/** The note, the instrument and the power are no block changes in 1.7.10, so observers have to be told. */
@Mixin(BlockNote.class)
public abstract class MixinBlockNote extends BlockContainer {

    private MixinBlockNote(Material material) {
        super(material);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        etfu$updateInstrument(world, x, y, z);
    }

    @Inject(method = "onNeighborBlockChange", at = @At("HEAD"))
    private void etfu$observeInstrument(World world, int x, int y, int z, Block neighbor, CallbackInfo ci) {
        if (etfu$updateInstrument(world, x, y, z)) {
            BlockObserver.notifyObserversOf(world, x, y, z);
        }
    }

    @Inject(
        method = "onNeighborBlockChange",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/tileentity/TileEntityNote;previousRedstoneState:Z",
            opcode = Opcodes.PUTFIELD))
    private void etfu$observePower(World world, int x, int y, int z, Block neighbor, CallbackInfo ci) {
        BlockObserver.notifyObserversOf(world, x, y, z);
    }

    private static boolean etfu$updateInstrument(World world, int x, int y, int z) {
        return !world.isRemote && world.getTileEntity(x, y, z) instanceof INoteBlockInstrument note
            && note.etfu$updateInstrument();
    }
}
