package ganymedes01.etfuturum.client.particle;

import net.minecraft.world.World;

public class BubbleColumnFX extends DeferredBubbleFX {

    public BubbleColumnFX(World world, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        super(world, x, y, z, xSpeed, ySpeed, zSpeed);
        // lasts longer than a normal bubble
        this.particleMaxAge = (int) (40.0D / (this.worldObj.rand.nextDouble() * 0.8D + 0.2D));
    }

    @Override
    public void onUpdate() {
        // Rises faster than a normal bubble
        this.motionY += 0.003D;
        super.onUpdate();
    }
}
