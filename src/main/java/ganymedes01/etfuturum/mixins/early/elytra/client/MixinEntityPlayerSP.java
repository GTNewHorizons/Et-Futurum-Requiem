package ganymedes01.etfuturum.mixins.early.elytra.client;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.MovementInput;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.authlib.GameProfile;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.elytra.ElytraFlight;
import ganymedes01.etfuturum.network.StartElytraFlyingMessage;

@Mixin(EntityPlayerSP.class)
public abstract class MixinEntityPlayerSP extends AbstractClientPlayer {

    @Shadow
    public MovementInput movementInput;

    @Unique
    private boolean etfu$wasJumpPressed;

    private MixinEntityPlayerSP(World world, GameProfile profile) {
        super(world, profile);
    }

    /** After the keys were read, before the player moves. */
    @Inject(
        method = "onLivingUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/AbstractClientPlayer;onLivingUpdate()V"))
    private void etfu$takeOffOnJump(CallbackInfo ci) {
        if (movementInput.jump && !etfu$wasJumpPressed && ElytraFlight.tryTakeOff(this)) {
            EtFuturum.networkWrapper.sendToServer(new StartElytraFlyingMessage());
        }
        etfu$wasJumpPressed = movementInput.jump;
    }
}
