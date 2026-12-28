package ganymedes01.etfuturum.mixins.early.tippedarrow;

import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import ganymedes01.etfuturum.entities.EntityTippedArrow;

@Mixin(EntityArrow.class)
public class MixinEntityArrow {

    @ModifyArg(
        method = "onCollideWithPlayer",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/player/InventoryPlayer;addItemStackToInventory(Lnet/minecraft/item/ItemStack;)Z"))
    private ItemStack etfuturum$pickUpTippedArrow(ItemStack original) {
        return (Object) this instanceof EntityTippedArrow tipped ? tipped.getArrow()
            .copy() : original;
    }
}
