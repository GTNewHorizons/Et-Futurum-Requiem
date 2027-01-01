package ganymedes01.etfuturum.mixins.early.elytra.lowpose.client;

import net.minecraft.client.renderer.EntityRenderer;
import net.minecraft.entity.EntityLivingBase;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import ganymedes01.etfuturum.elytra.ILowPosePlayer;

@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    /** Vanilla puts the camera {@code yOffset - 1.62} below the position. */
    @WrapOperation(
        method = "orientCamera",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/EntityLivingBase;yOffset:F",
            opcode = Opcodes.GETFIELD))
    private float etfu$lowerCamera(EntityLivingBase viewer, Operation<Float> original,
        @Local(argsOnly = true) float partialTicks) {
        float yOffset = original.call(viewer);
        return viewer instanceof ILowPosePlayer player ? yOffset + player.etfu$getEyeDrop(partialTicks) : yOffset;
    }
}
