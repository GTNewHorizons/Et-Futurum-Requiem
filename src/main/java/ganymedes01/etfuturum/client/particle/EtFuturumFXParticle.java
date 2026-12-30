package ganymedes01.etfuturum.client.particle;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.OpenGLHelper;
import ganymedes01.etfuturum.core.utils.RandomXoshiro256StarStar;

public class EtFuturumFXParticle extends EntityFX {

    protected int color;
    protected int textures;
    protected int currentTexture = 0;
    protected boolean fadeAway;
    /** Red, green and blue from 0 to 1, or null if the colour stays. */
    private float[] fadeColor;
    float particleAngle;
    float prevParticleAngle;
    protected boolean usesSheet;
    protected final ResourceLocation[] resourceLocations;

    protected static final Random particleRand = new RandomXoshiro256StarStar();

    public EtFuturumFXParticle(World world, double x, double y, double z, double mx, double my, double mz, int maxAge,
        float scale, int color, String texture, int textures) {
        super(world, x, y, z, 0, 0, 0);
        rand = particleRand;
        this.textures = textures;
        resourceLocations = loadTextures(world, x, y, z, texture == null ? null : new ResourceLocation(texture));
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.motionX = mx;
        this.motionY = my;
        this.motionZ = mz;
        this.particleMaxAge = maxAge;
        this.noClip = true;
        this.color = color;
        this.particleScale = scale;
        particleAlpha = (this.color >> 24 & 0xff) / 255F;
        particleRed = (this.color >> 16 & 0xff) / 255F;
        particleGreen = (this.color >> 8 & 0xff) / 255F;
        particleBlue = (this.color & 0xff) / 255F;
    }

    protected ResourceLocation[] loadTextures(World world, double x, double y, double z, ResourceLocation texture) {
        this.usesSheet = texture != null && texture.toString()
            .equals("minecraft:textures/particle/particles.png");
        ResourceLocation[] newRS = new ResourceLocation[usesSheet ? 1 : textures];
        if (textures == 1 || usesSheet) {
            newRS[0] = texture;
        } else for (int i = 0; i < textures; i++) {
            String textureName = texture.toString();
            int length = textureName.length();
            newRS[i] = new ResourceLocation(
                textureName.substring(0, length - 4) + "_" + i + textureName.substring(length - 4));
        }
        return newRS;
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rx, float rxz, float rz, float ryz,
        float rxy) {
        int prevTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(resourceLocations[usesSheet ? 0 : currentTexture % textures]);

        OpenGLHelper.enableBlend();
        OpenGLHelper.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glPushMatrix();
        float ipx = (float) (this.prevPosX + (this.posX - this.prevPosX) * partialTicks - EntityFX.interpPosX);
        float ipy = (float) (this.prevPosY + (this.posY - this.prevPosY) * partialTicks - EntityFX.interpPosY);
        float ipz = (float) (this.prevPosZ + (this.posZ - this.prevPosZ) * partialTicks - EntityFX.interpPosZ);
        if (particleAngle != 0) {
            Vec3 ipNormVec = Vec3.createVectorHelper(ipx, ipy, ipz)
                .normalize();
            double angle = Math
                .toDegrees(this.prevParticleAngle + (this.particleAngle - this.prevParticleAngle) * partialTicks);

            GL11.glTranslatef(ipx, ipy, ipz);
            GL11.glRotated(angle, ipNormVec.xCoord, ipNormVec.yCoord, ipNormVec.zCoord);
            GL11.glTranslatef(-ipx, -ipy, -ipz);
        }

        double minU = usesSheet ? particleTextureIndexX / 16.0D : 0;
        double minV = usesSheet ? particleTextureIndexY / 16.0D : 0;
        double textureSize = usesSheet ? 0.0624375D : 1;
        double size = 0.1D * particleScale;

        tessellator.startDrawingQuads();
        tessellator.setBrightness(getBrightnessForRender(partialTicks));
        tessellator.setColorRGBA_F(particleRed, particleGreen, particleBlue, particleAlpha);
        for (int corner = 0; corner < 4; corner++) {
            int right = corner < 2 ? -1 : 1;
            int up = corner == 1 || corner == 2 ? 1 : -1;
            tessellator.addVertexWithUV(
                ipx + (right * rx + up * ryz) * size,
                ipy + up * rxz * size,
                ipz + (right * rz + up * rxy) * size,
                right < 0 ? minU + textureSize : minU,
                up < 0 ? minV + textureSize : minV);
        }
        tessellator.draw();

        GL11.glPopMatrix();

        OpenGLHelper.disableBlend();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex);
    }

    /** @param index position in a sheet of 16 by 16 pictures */
    @Override
    public void setParticleTextureIndex(int index) {
        if (!usesSheet) {
            throw new IllegalStateException(getClass().getSimpleName() + " has no texture sheet");
        }
        particleTextureIndexX = index % 16;
        particleTextureIndexY = index / 16;
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

    /** Sets the colour this particle turns to in the second half of its life. */
    public void setColorFade(int rgb) {
        fadeColor = new float[] { (rgb >> 16 & 0xff) / 255F, (rgb >> 8 & 0xff) / 255F, (rgb & 0xff) / 255F };
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        prevParticleAngle = particleAngle;

        float life = (float) particleAge / particleMaxAge;
        if (life > 0.5F) {
            if (fadeAway) particleAlpha = 1.5F - life;
            if (fadeColor != null) {
                particleRed += (fadeColor[0] - particleRed) * 0.2F;
                particleGreen += (fadeColor[1] - particleGreen) * 0.2F;
                particleBlue += (fadeColor[2] - particleBlue) * 0.2F;
            }
        }
    }
}
