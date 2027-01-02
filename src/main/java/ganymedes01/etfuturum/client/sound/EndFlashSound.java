package ganymedes01.etfuturum.client.sound;

import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import cpw.mods.fml.client.FMLClientHandler;
import ganymedes01.etfuturum.lib.Reference;

public class EndFlashSound extends MovingSound {

    /** From the camera to the sound */
    private final Vec3 offset = Vec3.createVectorHelper(0, 0, 10);

    public EndFlashSound(float xAngle, float yAngle) {
        super(new ResourceLocation(Reference.MCAssetVer + ":weather.end_flash"));
        field_147666_i = ISound.AttenuationType.NONE; // attenuationType
        offset.rotateAroundX((float) Math.toRadians(-xAngle));
        offset.rotateAroundY((float) Math.toRadians(-yAngle));
        update();
    }

    @Override
    public void update() {
        Entity camera = FMLClientHandler.instance()
            .getClient().renderViewEntity;
        if (camera != null) {
            xPosF = (float) (camera.posX + offset.xCoord);
            yPosF = (float) (camera.posY + offset.yCoord);
            zPosF = (float) (camera.posZ + offset.zCoord);
        }
    }
}
