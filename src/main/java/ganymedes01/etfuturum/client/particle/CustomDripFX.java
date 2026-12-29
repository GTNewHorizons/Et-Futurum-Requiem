package ganymedes01.etfuturum.client.particle;

import net.minecraft.block.material.Material;
import net.minecraft.client.particle.EntityDropParticleFX;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** A vanilla water or lava drop with its own colour and sound. */
public class CustomDripFX extends EntityDropParticleFX {

    private final float red;
    private final float green;
    private final float blue;
    private String dripSound;

    /** @param splashes breaks like water, otherwise it stays on the ground like lava */
    public CustomDripFX(World world, double x, double y, double z, String dripSound, int color, boolean splashes) {
        super(world, x, y, z, splashes ? Material.water : Material.lava);
        red = (color >> 16 & 0xff) / 255F;
        green = (color >> 8 & 0xff) / 255F;
        blue = (color & 0xff) / 255F;
        this.dripSound = dripSound;
        setRBGColorF(red, green, blue);
        setAlphaF((color >> 24 & 0xff) / 255F);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        setRBGColorF(red, green, blue);
        if (onGround && dripSound != null) {
            worldObj.playSound(posX, posY, posZ, dripSound, 1, 1, false);
            dripSound = null;
        }
    }

    /** Vanilla lava drops glow. */
    @Override
    public int getBrightnessForRender(float partialTicks) {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        return worldObj.blockExists(x, y, z) ? worldObj.getLightBrightnessForSkyBlocks(x, y, z, 0) : 0;
    }
}
