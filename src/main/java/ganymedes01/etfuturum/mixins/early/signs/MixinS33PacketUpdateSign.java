package ganymedes01.etfuturum.mixins.early.signs;

import net.minecraft.network.play.server.S33PacketUpdateSign;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import ganymedes01.etfuturum.ducks.ISign;

@Mixin(S33PacketUpdateSign.class)
public class MixinS33PacketUpdateSign {

    /** Vanilla allows 15 characters, formatting codes included, and disconnects the player if a line is longer */
    @ModifyArg(
        method = "readPacketData",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/network/PacketBuffer;readStringFromBuffer(I)Ljava/lang/String;"))
    private int raiseLineLimit(int limit) {
        return Math.max(limit, ISign.MAX_LINE_LENGTH);
    }
}
