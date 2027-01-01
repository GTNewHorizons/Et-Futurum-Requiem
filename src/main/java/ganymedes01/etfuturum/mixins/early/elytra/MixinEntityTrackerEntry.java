package ganymedes01.etfuturum.mixins.early.elytra;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityTrackerEntry;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import ganymedes01.etfuturum.elytra.ElytraFlight;

@Mixin(EntityTrackerEntry.class)
public class MixinEntityTrackerEntry {

    @Shadow
    public Entity myEntity;

    /** Vanilla does not send the speed of players, but other clients need it for the pose of a gliding one. */
    @ModifyExpressionValue(
        method = { "sendLocationToAllClients", "tryStartWachingThis" },
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/entity/EntityTrackerEntry;sendVelocityUpdates:Z",
            opcode = Opcodes.GETFIELD))
    private boolean etfu$sendSpeedOfGliders(boolean sendVelocityUpdates) {
        return sendVelocityUpdates || ElytraFlight.isGliding(myEntity);
    }
}
