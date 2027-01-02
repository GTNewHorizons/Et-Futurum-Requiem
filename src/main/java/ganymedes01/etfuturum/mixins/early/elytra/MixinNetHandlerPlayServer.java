package ganymedes01.etfuturum.mixins.early.elytra;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import ganymedes01.etfuturum.elytra.ElytraFlight;
import ganymedes01.etfuturum.gamerule.DisableElytraMovementCheck;

@Mixin(NetHandlerPlayServer.class)
public class MixinNetHandlerPlayServer {

    @Shadow
    public EntityPlayerMP playerEntity;

    /** The square of the distance a player may move with one packet. */
    @ModifyExpressionValue(method = "processPlayer", at = @At(value = "CONSTANT", args = "doubleValue=100.0"))
    private double etfu$allowFastGliding(double limit) {
        if (!ElytraFlight.isGliding(playerEntity)) return limit;
        boolean unlimited = playerEntity.worldObj.getGameRules()
            .getGameRuleBooleanValue(DisableElytraMovementCheck.GAMERULE_NAME);
        return unlimited ? Double.POSITIVE_INFINITY : limit * 3;
    }
}
