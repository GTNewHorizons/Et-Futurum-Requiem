package ganymedes01.etfuturum.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFlameFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import ganymedes01.etfuturum.client.OpenGLHelper;

/**
 * The vanilla flame with its own texture.
 */
public class SoulFlameFX extends EntityFlameFX {

    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/particle/soul_fire_flame.png");

    private static final IIcon WHOLE_TEXTURE = new TextureAtlasSprite("soul_fire_flame") {

        @Override
        public float getMinU() {
            return 0.0F;
        }

        @Override
        public float getMaxU() {
            return 1.0F;
        }

        @Override
        public float getMinV() {
            return 0.0F;
        }

        @Override
        public float getMaxV() {
            return 1.0F;
        }
    };

    public SoulFlameFX(World world, double x, double y, double z, double mX, double mY, double mZ) {
        super(world, x, y, z, mX, mY, mZ);
        this.particleIcon = WHOLE_TEXTURE;
    }

    public SoulFlameFX(World world, double x, double y, double z) {
        this(world, x, y, z, 0, 0, 0);
    }

    @Override
    public int getFXLayer() {
        return 3; // The only layer where a particle binds its own texture
    }

    @Override
    public void setParticleTextureIndex(int index) {
        // Called by the vanilla constructor, but throws outside of layer 0
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rx, float rxz, float rz, float ryz,
        float rxy) {
        int prevTex = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TEXTURE);
        OpenGLHelper.enableBlend();
        OpenGLHelper.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        tessellator.startDrawingQuads();
        tessellator.setBrightness(getBrightnessForRender(partialTicks));
        super.renderParticle(tessellator, partialTicks, rx, rxz, rz, ryz, rxy);
        tessellator.draw();

        OpenGLHelper.disableBlend();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex);
    }
}
