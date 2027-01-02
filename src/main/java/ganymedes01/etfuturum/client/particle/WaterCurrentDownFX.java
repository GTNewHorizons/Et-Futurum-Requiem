package ganymedes01.etfuturum.client.particle;

import net.minecraft.block.material.Material;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** A bubble that sinks in a circle around the middle of a bubble column. */
public class WaterCurrentDownFX extends DeferredBubbleFX {

    private static final double RADIUS = 0.47;

    private final double middleX;
    private final double middleZ;
    private double angle = rand.nextDouble() * 2 * Math.PI;

    public WaterCurrentDownFX(World world, double x, double y, double z) {
        super(world, x, y, z, 0, 0, 0);
        middleX = x;
        middleZ = z;
        particleMaxAge = 30 + rand.nextInt(60);
        moveOnCircle(y);
    }

    private void moveOnCircle(double y) {
        setPosition(middleX + RADIUS * Math.cos(angle), y, middleZ + RADIUS * Math.sin(angle));
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        angle += 0.08;
        moveOnCircle(posY - 0.05);

        boolean inWater = worldObj
            .getBlock(MathHelper.floor_double(posX), MathHelper.floor_double(posY), MathHelper.floor_double(posZ))
            .getMaterial() == Material.water;
        if (particleAge++ >= particleMaxAge || !inWater) setDead();
    }
}
