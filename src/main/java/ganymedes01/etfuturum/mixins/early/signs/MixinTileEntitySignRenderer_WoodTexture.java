package ganymedes01.etfuturum.mixins.early.signs;

import net.minecraft.client.model.ModelSign;
import net.minecraft.client.renderer.tileentity.TileEntitySignRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import ganymedes01.etfuturum.client.renderer.tileentity.TileEntityWoodSignRenderer;

/** Angelica redirects this call to a cached mesh that always uses the oak texture, so skip that for our signs. */
@Mixin(TileEntitySignRenderer.class)
public class MixinTileEntitySignRenderer_WoodTexture {

    @WrapOperation(
        method = "renderTileEntityAt(Lnet/minecraft/tileentity/TileEntitySign;DDDF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelSign;renderSign()V"))
    private void etfuturum$keepWoodTexture(ModelSign model, Operation<Void> original) {
        if ((Object) this instanceof TileEntityWoodSignRenderer) {
            model.renderSign();
        } else {
            original.call(model);
        }
    }
}
