package ganymedes01.etfuturum.client.sound;

import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import ganymedes01.etfuturum.elytra.ElytraFlight;
import ganymedes01.etfuturum.elytra.IElytraPlayer;
import ganymedes01.etfuturum.lib.Reference;

/** The wind in the player's own ears. */
public class ElytraGlideSound extends MovingSound {

    /** The sound handler stops sounds with a volume of 0. */
    private static final float SILENT = 0.001F;

    private final EntityPlayer player;
    private int age;

    public ElytraGlideSound(EntityPlayer player) {
        super(new ResourceLocation(Reference.MCAssetVer + ":item.elytra.flying"));
        this.player = player;
        repeat = true;
        volume = SILENT;
        moveToPlayer();
    }

    @Override
    public void update() {
        int glidingTicks = ((IElytraPlayer) player).etfu$getTicksElytraFlying();
        age++;
        if (player.isDead || glidingTicks == 0 && age > 20) {
            donePlaying = true;
            return;
        }
        moveToPlayer();
        float loudness = (float) Math.min(ElytraFlight.getSpeedSquared(player) / 4, 1);
        float fadeIn = MathHelper.clamp_float((glidingTicks - 20) / 20F, 0, 1);
        volume = Math.max(loudness * fadeIn, SILENT);
        field_147663_c /* pitch */ = 1 + Math.max(volume - 0.8F, 0);
    }

    private void moveToPlayer() {
        xPosF = (float) player.posX;
        yPosF = (float) player.posY;
        zPosF = (float) player.posZ;
    }
}
