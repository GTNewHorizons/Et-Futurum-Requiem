package ganymedes01.etfuturum.mixins.early.dyedbeds;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import ganymedes01.etfuturum.blocks.itemblocks.ItemBlockDyedBed;

/** Dyed beds are placed by the vanilla bed item, so it has to place the bed that is held. */
@Mixin(ItemBed.class)
public class MixinItemBed {

    @ModifyExpressionValue(
        method = "onItemUse",
        at = @At(value = "FIELD", target = "Lnet/minecraft/init/Blocks;bed:Lnet/minecraft/block/Block;"))
    private Block placeDyedBed(Block bed, @Local(argsOnly = true) ItemStack stack) {
        return stack.getItem() instanceof ItemBlockDyedBed dyedBed ? dyedBed.field_150939_a : bed;
    }
}
