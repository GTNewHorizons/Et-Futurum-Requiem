package ganymedes01.etfuturum.mixins.early.oreveins;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenMinable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import ganymedes01.etfuturum.world.generate.WorldGenFilteredVein;

@Mixin(WorldGenMinable.class)
public class MixinWorldGenMinable {

    @WrapOperation(
        method = "generate",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/block/Block;isReplaceableOreGen(Lnet/minecraft/world/World;IIILnet/minecraft/block/Block;)Z",
            remap = false))
    private boolean etfuturum$filterVein(Block block, World world, int x, int y, int z, Block target,
        Operation<Boolean> original) {
        if ((Object) this instanceof WorldGenFilteredVein vein) {
            return vein.canReplace(world, x, y, z, block, target);
        }
        return original.call(block, world, x, y, z, target);
    }
}
