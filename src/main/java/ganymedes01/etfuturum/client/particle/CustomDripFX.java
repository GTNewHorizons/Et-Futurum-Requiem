package ganymedes01.etfuturum.client.particle;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.particle.EntityDropParticleFX;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/** A vanilla water or lava drop with its own colour and sound. */
public class CustomDripFX extends EntityDropParticleFX {

    private final float red;
    private final float green;
    private final float blue;
    private final boolean splashes;
    private String dripSound;

    /** @param splashes breaks like water, otherwise it stays on the ground like lava */
    public CustomDripFX(World world, double x, double y, double z, String dripSound, int color, boolean splashes) {
        super(world, x, y, z, splashes ? Material.water : Material.lava);
        red = (color >> 16 & 0xff) / 255F;
        green = (color >> 8 & 0xff) / 255F;
        blue = (color & 0xff) / 255F;
        this.splashes = splashes;
        this.dripSound = dripSound;
        setRBGColorF(red, green, blue);
        setAlphaF((color >> 24 & 0xff) / 255F);
        // Vanilla shrinks the box towards one corner, and the drop would fall beside its place
        setPosition(posX, posY, posZ);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        setRBGColorF(red, green, blue);
        if (onGround && dripSound != null) {
            worldObj.playSound(posX, posY, posZ, dripSound, 1, 1, false);
            dripSound = null;
        }
        boolean tooOld = particleMaxAge < 0;
        boolean splashed = onGround && splashes;
        if (isDead && !tooOld && !splashed && isBesideBlock()) {
            isDead = false;
        }
    }

    /** Vanilla also ends a drop that is only next to a thin block, like a dripstone or an open trapdoor. */
    private boolean isBesideBlock() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        Block block = worldObj.getBlock(x, y, z);
        if (!block.getMaterial()
            .isSolid()) return false;
        block.setBlockBoundsBasedOnState(worldObj, x, y, z);
        AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(worldObj, x, y, z);
        return box == null || !box.isVecInside(Vec3.createVectorHelper(posX, posY, posZ));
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
