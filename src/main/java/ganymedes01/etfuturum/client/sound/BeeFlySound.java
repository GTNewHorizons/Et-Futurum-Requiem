package ganymedes01.etfuturum.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.util.ResourceLocation;

import ganymedes01.etfuturum.entities.EntityBee;
import ganymedes01.etfuturum.lib.Reference;

/** The buzzing of a flying bee, louder the faster it flies. */
public class BeeFlySound extends MovingSound {

    /** 1.7.10 drops sounds that start silent. */
    private static final float SILENT = 0.001F;

    private final EntityBee bee;
    private final boolean angry;

    public BeeFlySound(EntityBee bee) {
        super(
            new ResourceLocation(
                Reference.MCAssetVer + (bee.isAngry() ? ":entity.bee.loop_aggressive" : ":entity.bee.loop")));
        this.bee = bee;
        angry = bee.isAngry();
        repeat = true;
        volume = SILENT;
    }

    @Override
    public void update() {
        if (donePlaying) {
            return;
        }
        // In singleplayer the server's bees join a world here, too
        if (bee.isDead || !bee.worldObj.isRemote) {
            donePlaying = true;
        } else if (bee.isAngry() != angry) {
            donePlaying = true;
            Minecraft.getMinecraft()
                .getSoundHandler()
                .playDelayedSound(new BeeFlySound(bee), 1);
        } else {
            xPosF = (float) bee.posX;
            yPosF = (float) bee.posY;
            zPosF = (float) bee.posZ;
            float speed = (float) Math.hypot(bee.posX - bee.prevPosX, bee.posZ - bee.prevPosZ);
            volume = speed < 0.01F ? SILENT : Math.min(speed * 1.2F, 0.6F);
            field_147663_c = bee.isChild() ? 1.54F : 0.98F; // pitch
        }
    }
}
