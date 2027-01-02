package ganymedes01.etfuturum.mixins.early.elytra.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import ganymedes01.etfuturum.elytra.ElytraFlight;
import ganymedes01.etfuturum.elytra.IElytraPlayer;

@Mixin(ModelBiped.class)
public class MixinModelBiped {

    @Shadow
    public boolean isSneak;

    /** The head is bent back to look ahead, and the walking gets less the faster the flight is. */
    @WrapMethod(method = "setRotationAngles")
    private void etfu$glide(float limbSwing, float limbSwingAmount, float ageInTicks, float headYaw, float headPitch,
        float scale, Entity entity, Operation<Void> original) {
        if (ElytraFlight.isGliding(entity) && ((IElytraPlayer) entity).etfu$getTicksElytraFlying() >= 5) {
            double speed = ElytraFlight.getSpeedSquared(entity) / 0.2D;
            limbSwing = ageInTicks;
            limbSwingAmount /= (float) Math.max(speed * speed * speed, 1);
            headPitch = -45;
            isSneak = false;
        }
        original.call(limbSwing, limbSwingAmount, ageInTicks, headYaw, headPitch, scale, entity);
    }
}
