package ganymedes01.etfuturum.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.world.World;

import ganymedes01.etfuturum.core.utils.RandomXoshiro256StarStar;

public class CustomParticles {

    protected static Random rand = new RandomXoshiro256StarStar();

    public static EntityFX spawnInvisibleBlockParticle(World world, double x, double y, double z) {
        EntityFX particle = new InnerBlockParticleFX(world, x, y, z);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnCopperWaxOnParticle(World world, double x, double y, double z) {
        EntityFX particle = new CopperGlowFX(world, x, y, z, 0xFFFFA32C);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnCopperWaxOffParticle(World world, double x, double y, double z) {
        EntityFX particle = new CopperGlowFX(world, x, y, z, 0xFFFFFFFF);
        return spawnParticle(world, particle);

    }

    public static EntityFX spawnCopperScrapeParticle(World world, double x, double y, double z) {
        EntityFX particle = new CopperGlowFX(world, x, y, z, 0xFF78DAC1);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnBlackHeartParticle(World world, double x, double y, double z) {
        EntityFX particle = new BlackHeartFX(world, x, y, z);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnEndRodParticle(World world, double x, double y, double z) {
        EntityFX particle = new EndRodFX(world, x, y, z);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnFallingDustParticle(World world, double x, double y, double z, int color) {
        EntityFX particle = new FallingDustFX(world, x, y, z, color);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnDrippingParticle(World world, double x, double y, double z, int color) {
        return spawnDrippingParticleWithSound(world, x, y, z, null, color, false);
    }

    public static EntityFX spawnDrippingParticle(World world, double x, double y, double z, int color,
        boolean splashes) {
        return spawnDrippingParticleWithSound(world, x, y, z, null, color, splashes);
    }

    public static EntityFX spawnDrippingParticleWithSound(World world, double x, double y, double z, String sound,
        int color) {
        return spawnDrippingParticleWithSound(world, x, y, z, sound, color, false);
    }

    public static EntityFX spawnDrippingParticleWithSound(World world, double x, double y, double z, String sound,
        int color, boolean splashes) {
        EntityFX particle = new CustomDripFX(world, x, y, z, sound, color, splashes);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnBeeNectarParticle(World world, double x, double y, double z) {
        EntityFX particle = new BeeNectarFX(world, x, y, z);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnCherryLeaf(World world, double x, double y, double z) {
        EntityFX particle = new CherryLeafFX(world, x, y, z);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnSoulFlame(World world, double x, double y, double z, double mX, double mY, double mZ) {
        EntityFX particle = new SoulFlameFX(world, x, y, z, mX, mY, mZ);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnSoulFlame(World world, double x, double y, double z) {
        EntityFX particle = new SoulFlameFX(world, x, y, z);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnBubbleColumnUp(World world, double x, double y, double z, double xSpeed, double ySpeed,
        double zSpeed) {
        EntityFX particle = new BubbleColumnFX(world, x, y, z, xSpeed, ySpeed, zSpeed);
        return spawnParticle(world, particle);
    }

    public static EntityFX spawnWaterCurrentDown(World world, double x, double y, double z) {
        EntityFX particle = new WaterCurrentDownFX(world, x, y, z);
        return spawnParticle(world, particle);
    }

    protected static EntityFX spawnParticle(World world, EntityFX entityFX) {
        if (world.isRemote) {
            Minecraft.getMinecraft().effectRenderer.addEffect(entityFX);
            return entityFX;
        }
        return null;
    }
}
