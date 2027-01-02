package ganymedes01.etfuturum.mixins.early.elytra.lowpose.client;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import ganymedes01.etfuturum.elytra.ILowPosePlayer;

@Mixin(EntityPlayer.class)
public abstract class MixinEntityPlayer implements ILowPosePlayer {

    /** Aiming starts here. Vanilla does not interpolate the eye height, but the camera is where it is between ticks. */
    @ModifyReturnValue(method = "getPosition", at = @At("RETURN"))
    private Vec3 etfu$aimFromCamera(Vec3 position, float partialTicks) {
        position.yCoord += etfu$getEyeDrop(1) - etfu$getEyeDrop(partialTicks);
        return position;
    }
}
