package ganymedes01.etfuturum.client.particle;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.World;

/** Dust that trickles from under sand and other falling blocks. */
public class FallingDustFX extends EtFuturumFXParticle {

    private static final int FRAMES = 8;

    /** Radians per tick. */
    private final float spin;

    public FallingDustFX(World world, double x, double y, double z, int color) {
        super(world, x, y, z, 0, 0, 0, randomAge(), 0.675F, color, "textures/particle/particles.png", FRAMES);
        noClip = false;
        spin = (rand.nextFloat() - 0.5F) * 0.1F * (float) (2 * Math.PI);
        particleAngle = prevParticleAngle = rand.nextFloat() * (float) (2 * Math.PI);
        setParticleTextureIndex(FRAMES - 1);
    }

    private static int randomAge() {
        return (int) (32 / (0.2 + particleRand.nextDouble() * 0.8) * 0.9);
    }

    @Override
    public void onUpdate() {
        double motionBefore = motionY;
        super.onUpdate();
        // Without the drag that vanilla adds
        motionY = Math.max(motionBefore - 0.003, -0.14);

        particleAngle += spin;
        if (onGround) particleAngle = prevParticleAngle = 0;
        setParticleTextureIndex(FRAMES - 1 - FRAMES * particleAge / (particleMaxAge + 1));
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rx, float rxz, float rz, float ryz,
        float rxy) {
        float fullScale = particleScale;
        particleScale *= Math.min((particleAge + partialTicks) / particleMaxAge * 32, 1);
        super.renderParticle(tessellator, partialTicks, rx, rxz, rz, ryz, rxy);
        particleScale = fullScale;
    }
}
