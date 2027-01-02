package ganymedes01.etfuturum.mixins.early.elytra.client;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.util.Vec3;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import ganymedes01.etfuturum.elytra.ElytraFlight;
import ganymedes01.etfuturum.elytra.IElytraPlayer;

@Mixin(RenderPlayer.class)
public class MixinRenderPlayer {

    @Inject(method = "rotateCorpse(Lnet/minecraft/client/entity/AbstractClientPlayer;FFF)V", at = @At("TAIL"))
    private void etfu$layDown(AbstractClientPlayer player, float ageInTicks, float bodyYaw, float partialTicks,
        CallbackInfo ci) {
        if (!ElytraFlight.isGliding(player)) return;

        float ticks = ((IElytraPlayer) player).etfu$getTicksElytraFlying() + partialTicks;
        float lying = Math.min(ticks * ticks / 100, 1);
        float pitch = player.prevRotationPitch + (player.rotationPitch - player.prevRotationPitch) * partialTicks;
        GL11.glRotatef(-lying * (90 + pitch), 1, 0, 0);

        // Lean into turns, by the angle between the look direction and the movement seen from above
        Vec3 look = player.getLook(partialTicks);
        double ahead = look.xCoord * player.motionX + look.zCoord * player.motionZ;
        double sideways = look.zCoord * player.motionX - look.xCoord * player.motionZ;
        if (Math.abs(ahead) + Math.abs(sideways) > 0.0001D) {
            GL11.glRotatef((float) Math.toDegrees(Math.atan2(sideways, ahead)), 0, 1, 0);
        }
    }
}
